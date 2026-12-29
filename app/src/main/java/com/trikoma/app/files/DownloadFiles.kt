package com.trikoma.app.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.trikoma.app.settings.Global
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.UUID

/** 清单放在应用私有存储，避免把用户目录里同名的文件认作应用产物。 */
object DownloadFiles {
    private const val TREE = "download_tree"
    private const val GRANTS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    private fun settings(context: Context) = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
    private fun index(context: Context) = context.getSharedPreferences("download_files", Context.MODE_PRIVATE)
    private fun owner(id: String, file: File) = "owned:$id:${file.absolutePath}"
    private fun stamp(file: File) = "${file.length()}:${file.lastModified()}"

    @JvmStatic
    fun track(context: Context, id: String, file: File) {
        check(file.isFile && !Files.isSymbolicLink(file.toPath()))
        index(context).edit().putString(owner(id, file), stamp(file)).apply()
    }

    @JvmStatic
    fun owns(context: Context, id: String, file: File): Boolean =
        !Files.isSymbolicLink(file.toPath()) && index(context).getString(owner(id, file), null) == stamp(file)

    internal fun filesToRemove(root: File, dir: File, owns: (File) -> Boolean): List<File> {
        if (!dir.isDirectory || dir.absoluteFile != dir.canonicalFile ||
            !dir.toPath().startsWith(root.canonicalFile.toPath()) || dir.canonicalFile == root.canonicalFile
        ) return emptyList()
        return dir.listFiles().orEmpty().filter { it.isFile && !Files.isSymbolicLink(it.toPath()) && owns(it) }
    }

    @JvmStatic
    fun removeOwned(context: Context, id: String, dir: File?) {
        val root = Global.DOWNLOADFOLDER ?: return
        if (dir == null) return
        val ledger = index(context)
        val edit = ledger.edit()
        val files = filesToRemove(root, dir) { ledger.getString(owner(id, it), null) == stamp(it) }
        for (f in files) {
            if (f.delete()) edit.remove(owner(id, f))
        }
        edit.apply()
        if (files.isNotEmpty() && dir.list()?.isEmpty() == true) dir.delete()
    }

    @JvmStatic
    fun hide(context: Context, dir: File) {
        index(context).edit().putBoolean("hidden:${dir.absolutePath}", true).apply()
    }

    @JvmStatic
    fun unhide(context: Context, dir: File) {
        index(context).edit().remove("hidden:${dir.absolutePath}").apply()
    }

    fun hidden(context: Context, dir: File) = index(context).getBoolean("hidden:${dir.absolutePath}", false)

    fun tree(context: Context): String = settings(context).getString(TREE, "").orEmpty()

    private fun root(tree: Uri) =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun valid(context: Context, tree: Uri): Boolean {
        val cr = context.contentResolver
        if (cr.persistedUriPermissions.none { it.uri == tree && it.isReadPermission && it.isWritePermission }) return false
        val flags = DocumentsContract.Document.COLUMN_FLAGS
        return cr.query(root(tree), arrayOf(flags), null, null, null)?.use {
            it.moveToFirst() && it.getInt(0) and DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE != 0
        } == true
    }

    private fun release(context: Context, uri: String) {
        if (uri.isNotBlank() && uri != tree(context)) {
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), GRANTS) }
        }
    }

    fun select(context: Context, tree: Uri): Boolean = runCatching {
        val previous = tree(context)
        val resolver = context.contentResolver
        resolver.takePersistableUriPermission(tree, GRANTS)
        check(valid(context, tree))
        val probe = checkNotNull(DocumentsContract.createDocument(resolver, root(tree), "application/octet-stream",
            "TriKoma-check-${UUID.randomUUID()}"))
        try {
            checkNotNull(resolver.openOutputStream(probe)).use { it.write(1) }
            check(checkNotNull(resolver.openInputStream(probe)).use { it.read() } == 1)
        } finally {
            DocumentsContract.deleteDocument(resolver, probe)
        }
        check(settings(context).edit().putString(TREE, tree.toString()).remove("custom_download_path").commit())
        Global.initStorage(context)
        release(context, previous)
        true
    }.onFailure { release(context, tree.toString()) }.getOrDefault(false)

    fun reset(context: Context) {
        val previous = tree(context)
        settings(context).edit().remove(TREE).apply()
        release(context, previous)
    }

    @JvmStatic
    fun available(context: Context): Boolean = runCatching {
        val uri = tree(context)
        if (uri.isEmpty()) {
            val dir = Global.DOWNLOADFOLDER
            dir != null && (dir.isDirectory || dir.mkdirs()) && dir.canWrite()
        } else valid(context, Uri.parse(uri))
    }.getOrDefault(false)

    /** 只创建副本，保留用户已保存的文件。导出目录由提供方分配，按 URI 复用。 */
    @JvmStatic
    @Synchronized
    @Throws(IOException::class)
    fun export(context: Context, id: String, file: File) {
        val tree = tree(context)
        if (tree.isBlank()) return
        val prefs = index(context)
        val cr = context.contentResolver
        val key = "export:$tree:$id"
        val entry = "$key:${file.name}"
        if (prefs.getString(entry, null) == stamp(file)) return
        val dir = prefs.getString(key, null)?.let(Uri::parse) ?: run {
            val folder = DocumentsContract.createDocument(cr, root(Uri.parse(tree)),
                DocumentsContract.Document.MIME_TYPE_DIR, "TriKoma_" + id.replace(':', '_'))
                ?: throw IOException()
            check(prefs.edit().putString(key, folder.toString()).commit())
            folder
        }
        val mime = if (file.extension == "jpg") "image/jpeg" else "image/${file.extension}"
        val destination = DocumentsContract.createDocument(cr, dir, mime, file.name) ?: throw IOException()
        try {
            val copied = checkNotNull(cr.openOutputStream(destination)).use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            if (copied == 0L || copied != file.length()) throw IOException()
            prefs.edit().putString(entry, stamp(file)).putString("uri:$entry", destination.toString()).apply()
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(cr, destination) }
            throw e
        }
    }

    @JvmStatic
    fun restore(context: Context, id: String, dir: File) {
        val tree = tree(context)
        if (tree.isBlank() || hidden(context, dir) || dir.absoluteFile != dir.canonicalFile ||
            !dir.toPath().startsWith(Global.DOWNLOADFOLDER.canonicalFile.toPath())) return
        val prefix = "uri:export:$tree:$id:"
        val prefs = index(context)
        for ((key, uri) in prefs.all) {
            if (!key.startsWith(prefix) || uri !is String) continue
            val name = key.removePrefix(prefix)
            if (!name.matches(Regex("[0-9]{1,9}[.](jpg|jpeg|png|webp|gif)"))) continue
            val file = File(dir, name)
            if (file.exists() || (!dir.isDirectory && !dir.mkdirs())) continue
            runCatching {
                val temp = File.createTempFile("recover-", ".tmp", dir)
                try {
                    val bytes = checkNotNull(context.contentResolver.openInputStream(Uri.parse(uri))).use { input ->
                        temp.outputStream().use { input.copyTo(it) }
                    }
                    val expected = prefs.getString(key.removePrefix("uri:"), "")?.substringBefore(':')?.toLongOrNull()
                    if (bytes > 0 && bytes == expected && !file.exists() && temp.renameTo(file)) {
                        track(context, id, file)
                        prefs.edit().putString(key.removePrefix("uri:"), stamp(file)).apply()
                    }
                } finally {
                    temp.delete()
                }
            }
        }
    }
}
