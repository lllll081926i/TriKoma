package com.trikoma.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Proxy

class ProxyAndConfigTest {

    @Test
    fun appProxyConfig_directReturnsNullProxy() {
        val cfg = AppProxyConfig(type = AppProxyType.NONE, host = "127.0.0.1", port = 7890)
        assertFalse(cfg.isActive)
        assertNull(cfg.toJavaProxy())
    }

    @Test
    fun appProxyConfig_httpAndSocksBuildCorrectJavaProxy() {
        val http = AppProxyConfig(type = AppProxyType.HTTP, host = "127.0.0.1", port = 7890)
        assertTrue(http.isActive)
        val httpProxy = http.toJavaProxy()
        assertNotNull(httpProxy)
        assertEquals(Proxy.Type.HTTP, httpProxy!!.type())

        val socks = AppProxyConfig(type = AppProxyType.SOCKS, host = "192.168.1.5", port = 10808)
        assertTrue(socks.isActive)
        val socksProxy = socks.toJavaProxy()
        assertNotNull(socksProxy)
        assertEquals(Proxy.Type.SOCKS, socksProxy!!.type())
    }

    @Test
    fun isValidHostPort_rejectsInvalidInputs() {
        assertTrue(ProxyManager.isValidHostPort("127.0.0.1", "7890"))
        assertTrue(ProxyManager.isValidHostPort("proxy.local", "1080"))
        assertFalse(ProxyManager.isValidHostPort("", "7890"))
        assertFalse(ProxyManager.isValidHostPort("http://127.0.0.1", "7890"))
        assertFalse(ProxyManager.isValidHostPort("127.0.0.1", "0"))
        assertFalse(ProxyManager.isValidHostPort("127.0.0.1", "70000"))
        assertFalse(ProxyManager.isValidHostPort("127.0.0.1", "abc"))
    }
}
