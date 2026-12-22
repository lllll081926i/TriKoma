package com.trikoma.app.sources

import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSourceRegressionTest {

    @Test
    fun detectImageExtension_identifiesMagicHeadersAndFallbacks() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val gif = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)
        val webp = byteArrayOf(
            0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00,
            0x57, 0x45, 0x42, 0x50
        )
        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

        assertEquals("png", MultiSourceDownloader.detectImageExtension(png, png.size, "image/jpeg", "https://ex/a.jpg"))
        assertEquals("gif", MultiSourceDownloader.detectImageExtension(gif, gif.size, "image/jpeg", "https://ex/a.jpg"))
        assertEquals("webp", MultiSourceDownloader.detectImageExtension(webp, webp.size, null, "https://ex/a"))
        assertEquals("jpg", MultiSourceDownloader.detectImageExtension(jpg, jpg.size, null, "https://ex/a"))
        assertEquals("png", MultiSourceDownloader.detectImageExtension(ByteArray(2), 2, "image/png", "https://ex/a"))
        assertEquals("gif", MultiSourceDownloader.detectImageExtension(ByteArray(0), 0, null, "https://ex/a.gif?x=1"))
    }

    @Test
    fun jmComputeHasNextPage_respectsTotalAndPageBoundaries() {
        // 分类每页 80 条，共 100 条
        assertTrue(JmApiClient.computeHasNextPage(page = 1, itemsSize = 80, total = 100, defaultPageSize = 80))
        assertFalse(JmApiClient.computeHasNextPage(page = 2, itemsSize = 20, total = 100, defaultPageSize = 80))
        // 刚好满一页
        assertFalse(JmApiClient.computeHasNextPage(page = 1, itemsSize = 80, total = 80, defaultPageSize = 80))
        // 每页 20 条，共 50 条
        assertTrue(JmApiClient.computeHasNextPage(page = 1, itemsSize = 20, total = 50, defaultPageSize = 20))
        assertTrue(JmApiClient.computeHasNextPage(page = 2, itemsSize = 20, total = 50, defaultPageSize = 20))
        // 搜索每页 20 条，共 100 条：第 2 页仍应继续
        assertTrue(JmApiClient.computeHasNextPage(page = 2, itemsSize = 20, total = 100, defaultPageSize = 20))
        assertFalse(JmApiClient.computeHasNextPage(page = 3, itemsSize = 10, total = 50, defaultPageSize = 20))
        // 非末页因服务端过滤返回短页 (< 20 条)，只要 page * pageSize < total 仍应继续翻页
        assertTrue(JmApiClient.computeHasNextPage(page = 2, itemsSize = 15, total = 50, defaultPageSize = 20))
        // 无 total 回退
        assertTrue(JmApiClient.computeHasNextPage(page = 1, itemsSize = 20, total = 0, defaultPageSize = 20))
        assertFalse(JmApiClient.computeHasNextPage(page = 1, itemsSize = 19, total = 0, defaultPageSize = 20))
        assertFalse(JmApiClient.computeHasNextPage(page = 1, itemsSize = 0, total = 100, defaultPageSize = 20))
    }

    @Test
    fun ehParseImportedCookies_handlesJsonAndCookieStringFormats() {
        val fromHeader = EhCookieStore.parseImportedCookies("ipb_member_id=12345; ipb_pass_hash=abcdef; igneous=xyz")
        assertEquals("12345", fromHeader["ipb_member_id"])
        assertEquals("abcdef", fromHeader["ipb_pass_hash"])
        assertEquals("xyz", fromHeader["igneous"])

        val fromJsonArray = EhCookieStore.parseImportedCookies(
            """[{"name":"ipb_member_id","value":"999"},{"name":"ipb_pass_hash","value":"deadbeef"}]"""
        )
        assertEquals("999", fromJsonArray["ipb_member_id"])
        assertEquals("deadbeef", fromJsonArray["ipb_pass_hash"])
    }
}
