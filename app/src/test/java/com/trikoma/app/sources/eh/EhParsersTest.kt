package com.trikoma.app.sources.eh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EhParsersTest {

    @Test
    fun is509Url_detectsQuotaExhaustedImages() {
        assertTrue(EhParsers.is509Url("https://ehgt.org/g/509.gif"))
        assertTrue(EhParsers.is509Url("https://e-hentai.org/img/509s.gif"))
        assertFalse(EhParsers.is509Url("https://hath.network/h/abc/keystamp=123/001.jpg"))
    }

    @Test
    fun parseImportedCookies_supportsRawHeaderJsonObjectAndCookieEditorArray() {
        val headerParsed = EhCookieStore.parseImportedCookies("ipb_member_id=12345; ipb_pass_hash=abcdef0123456789; igneous=xyz999")
        assertEquals("12345", headerParsed["ipb_member_id"])
        assertEquals("abcdef0123456789", headerParsed["ipb_pass_hash"])
        assertEquals("xyz999", headerParsed["igneous"])

        val objParsed = EhCookieStore.parseImportedCookies("""{"ipb_member_id":"777","ipb_pass_hash":"hash777","igneous":"ig777"}""")
        assertEquals("777", objParsed["ipb_member_id"])
        assertEquals("hash777", objParsed["ipb_pass_hash"])

        val arrParsed = EhCookieStore.parseImportedCookies(
            """[{"name":"ipb_member_id","value":"888"},{"name":"ipb_pass_hash","value":"hash888"}]"""
        )
        assertEquals("888", arrParsed["ipb_member_id"])
        assertEquals("hash888", arrParsed["ipb_pass_hash"])
    }

    @Test
    fun ehSessionState_rejectsMysteryIgneousForExAccess() {
        val mystery = EhSessionState(memberId = "123", passHash = "abc", igneous = "mystery")
        assertTrue(mystery.isLoggedIn)
        assertFalse(mystery.hasValidExAccess)

        val valid = EhSessionState(memberId = "123", passHash = "abc", igneous = "deadbeef1234")
        assertTrue(valid.hasValidExAccess)
    }

    @Test
    fun parseShowPageJson_extractsImageUrlAndReloadNl() {
        val sample = """{"i3":"<img id=\"img\" src=\"https://test.hath.network/h/1/001.jpg\" />","i6":"return nl('1234-5678')"}"""
        val resolved = EhParsers.parseShowPageJson(sample)
        assertEquals("https://test.hath.network/h/1/001.jpg", resolved.imageUrl)
        assertEquals("1234-5678", resolved.reloadNl)
    }

    @Test
    fun parseMpvData_extractsMpvKeyAndImageKeys() {
        val html = """
            <script>
            var mpvkey = "abc123mpv";
            var imagelist = [{"n":"001.jpg","k":"key001"},{"n":"002.jpg","k":"key002"}];
            </script>
        """.trimIndent()
        val parsed = EhParsers.parseMpvData(html)
        assertNotNull(parsed)
        assertEquals("abc123mpv", parsed!!.first)
        assertEquals(listOf("key001", "key002"), parsed.second)
    }
}
