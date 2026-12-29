package com.trikoma.app.ui.reader

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.settings.Global
import com.trikoma.app.utility.Utility
import java.io.File

internal fun readerImageName(source: SourceId, gallery: String, chapter: String, page: Int, ext: String): String {
    val chapterPart = if (chapter.isBlank()) "" else "_C$chapter"
    return "TriKoma_${source.dbKey}_$gallery${chapterPart}_P$page.$ext"
        .replace(Regex("[^A-Za-z0-9_.-]"), "_")
}

internal fun reserveImageFile(directory: File, fileName: String): File {
    if (!directory.isDirectory) directory.mkdirs()
    val base = fileName.substringBeforeLast('.')
    val extension = fileName.substringAfterLast('.')
    var candidate = File(directory, fileName)
    var sequence = 1
    while (!candidate.createNewFile()) {
        candidate = File(directory, "${base}_${sequence++}.$extension")
    }
    return candidate
}

internal fun imageMime(ext: String): String = when (ext.lowercase()) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    else -> "image/jpeg"
}

internal fun saveNhPage(context: Context, source: File, id: Int, page: Int, ext: String): Boolean = runCatching {
    val dir = Global.SCREENFOLDER ?: File(context.getExternalFilesDir(null) ?: context.filesDir, "TriKoma/Screen")
    val target = reserveImageFile(dir, readerImageName(SourceId.NHENTAI, id.toString(), "", page, ext))
    Utility.copyFile(source, target).also { if (!it) target.delete() }
}.getOrDefault(false)

internal fun exportReaderImage(context: Context, source: File, name: String): Boolean = runCatching {
    val mime = imageMime(name.substringAfterLast('.'))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TriKoma")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { output ->
                source.inputStream().use { check(it.copyTo(output) > 0) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
        } catch (e: Exception) {
            // 仅回滚本次创建、尚未发布的图片。
            resolver.delete(uri, null, null)
            throw e
        }
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "TriKoma")
        val file = reserveImageFile(dir, name)
        try {
            file.outputStream().use { output ->
                source.inputStream().use { check(it.copyTo(output) > 0) }
            }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf(mime), null)
    }
    true
}.getOrDefault(false)
