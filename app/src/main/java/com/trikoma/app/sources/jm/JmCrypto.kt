package com.trikoma.app.sources.jm

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * JMComic 加密通信与图像垂直切片还原引擎（零额外依赖，纯 JDK + Android Bitmap）。
 */
object JmCrypto {
    const val API_VERSION = "1.8.2"
    private const val API_TOKEN_SECRET = "185Hcomic3PAPP7R"
    private const val SCRAMBLE_THRESHOLD_LOW = 268850
    private const val SCRAMBLE_THRESHOLD_HIGH = 421926
    private val SLICE_SEEDS = intArrayOf(2, 4, 6, 8, 10, 12, 14, 16, 18, 20)

    fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(32)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            if (v < 0x10) sb.append('0')
            sb.append(v.toString(16))
        }
        return sb.toString()
    }

    fun generateToken(timestampSec: Long): String = md5Hex("$timestampSec$API_TOKEN_SECRET")

    fun decryptResponseData(base64Data: String, token: String): String {
        val keyBytes = token.toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"))
        val encrypted = Base64.getMimeDecoder().decode(base64Data)
        val decrypted = cipher.doFinal(encrypted)
        return String(decrypted, Charsets.UTF_8)
    }

    fun shouldDescramble(
        chapterId: Int,
        scrambleId: Int,
        pageName: String,
        speed: String
    ): Boolean {
        if (speed == "1") return false
        val cleanName = pageName.substringBefore('?').lowercase()
        if (cleanName.endsWith(".gif")) return false
        if (scrambleId > 0 && chapterId <= scrambleId) return false
        return chapterId >= SCRAMBLE_THRESHOLD_LOW
    }

    fun computeSliceCount(chapterId: Int, pageName: String): Int {
        val pageStr = pageName
            .substringBefore('?')
            .substringAfterLast('/')
            .substringBeforeLast('.')
        val hash = md5Hex("$chapterId$pageStr")
        var idx = hash.last().code
        if (chapterId in SCRAMBLE_THRESHOLD_LOW until SCRAMBLE_THRESHOLD_HIGH) {
            idx %= 10
        } else if (chapterId >= SCRAMBLE_THRESHOLD_HIGH) {
            idx %= 8
        }
        return SLICE_SEEDS.getOrElse(idx) { 10 }
    }

    /**
     * 对已按原始尺寸解码的 Bitmap 执行垂直条带精准还原。
     * 注意：输入必须为原图尺寸（禁止提前下采样），否则 h % seed 像素错位。
     */
    fun descrambleBitmap(
        source: Bitmap,
        chapterId: Int,
        pageName: String,
        scrambleId: Int,
        speed: String
    ): Bitmap {
        if (!shouldDescramble(chapterId, scrambleId, pageName, speed)) {
            return source
        }
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return source

        val slices = computeSliceCount(chapterId, pageName)
        if (slices <= 1 || height < slices) return source

        val outConfig = if (source.config == Bitmap.Config.RGB_565) {
            Bitmap.Config.RGB_565
        } else {
            Bitmap.Config.ARGB_8888
        }
        val output = Bitmap.createBitmap(width, height, outConfig)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            isDither = false
        }

        val baseSliceH = height / slices
        val remainder = height % slices
        val srcRect = Rect()
        val dstRect = Rect()

        for (i in 0 until slices) {
            var sliceH = baseSliceH
            var dstY = baseSliceH * i
            val srcY = height - baseSliceH * (i + 1) - remainder
            if (i == 0) {
                sliceH += remainder
            } else {
                dstY += remainder
            }
            srcRect.set(0, srcY, width, srcY + sliceH)
            dstRect.set(0, dstY, width, dstY + sliceH)
            canvas.drawBitmap(source, srcRect, dstRect, paint)
        }
        return output
    }

    /**
     * 离线下载专用：一次性在后台原尺寸解扰并压缩落盘为 WebP，后续离线阅读零 CPU 消耗。
     */
    fun descrambleAndSaveOffline(
        rawBytes: ByteArray,
        chapterId: Int,
        pageName: String,
        scrambleId: Int,
        speed: String,
        targetFile: File
    ): Boolean {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        if (!shouldDescramble(chapterId, scrambleId, pageName, speed)) {
            FileOutputStream(tempFile).use { it.write(rawBytes) }
            return tempFile.renameTo(targetFile)
        }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return false
        var descrambled: Bitmap? = null
        return try {
            descrambled = descrambleBitmap(raw, chapterId, pageName, scrambleId, speed)
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(tempFile).use { out ->
                descrambled.compress(format, 92, out)
            }
            tempFile.renameTo(targetFile)
        } finally {
            if (descrambled != null && descrambled !== raw) {
                descrambled.recycle()
            }
            raw.recycle()
            if (tempFile.exists()) tempFile.delete()
        }
    }
}
