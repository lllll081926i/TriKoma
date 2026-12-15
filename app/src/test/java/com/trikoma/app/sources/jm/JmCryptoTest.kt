package com.trikoma.app.sources.jm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class JmCryptoTest {

    @Test
    fun md5Hex_and_generateToken_areDeterministic32HexChars() {
        val hash = JmCrypto.md5Hex("hello")
        assertEquals("5d41402abc4b2a76b9719d911017c592", hash)

        val token = JmCrypto.generateToken(1700000000L)
        assertEquals(32, token.length)
        assertTrue(token.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun aes256Ecb_roundTrip_decryptsJsonPayload() {
        val ts = 1734200000L
        val token = JmCrypto.generateToken(ts)
        val plain = """{"img_host":"https://cdn-msp.jmapiproxy2.cc","version":"1.8.2"}"""

        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(token.toByteArray(Charsets.UTF_8), "AES"))
        val encryptedBase64 = Base64.getEncoder().encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)))

        val decrypted = JmCrypto.decryptResponseData(encryptedBase64, token)
        assertEquals(plain, decrypted)
    }

    @Test(expected = Exception::class)
    fun aes256Ecb_corruptedCiphertext_throwsInsteadOfSwallowing() {
        val token = JmCrypto.generateToken(1734200000L)
        JmCrypto.decryptResponseData("not_valid_base64_or_ciphertext!!!", token)
    }

    @Test
    fun shouldDescramble_respectsThresholdsGifAndSpeed() {
        assertFalse(JmCrypto.shouldDescramble(chapterId = 500000, scrambleId = 220980, pageName = "0001.gif", speed = ""))
        assertFalse(JmCrypto.shouldDescramble(chapterId = 500000, scrambleId = 220980, pageName = "0001.webp", speed = "1"))
        assertFalse(JmCrypto.shouldDescramble(chapterId = 220000, scrambleId = 220980, pageName = "0001.webp", speed = ""))
        assertFalse(JmCrypto.shouldDescramble(chapterId = 268849, scrambleId = 220980, pageName = "0001.webp", speed = ""))
        assertTrue(JmCrypto.shouldDescramble(chapterId = 450000, scrambleId = 220980, pageName = "0001.webp", speed = ""))
    }

    @Test
    fun computeSliceCount_returnsEvenSeedInValidRange() {
        val midSlices = JmCrypto.computeSliceCount(350000, "00001.webp")
        val highSlices = JmCrypto.computeSliceCount(500000, "00001.webp?v=123")
        assertTrue(midSlices in listOf(2, 4, 6, 8, 10, 12, 14, 16, 18, 20))
        assertTrue(highSlices in listOf(2, 4, 6, 8, 10, 12, 14, 16))
        // 相同章节与页名忽略 query 参数时结果一致
        assertEquals(highSlices, JmCrypto.computeSliceCount(500000, "00001.webp"))
    }
}
