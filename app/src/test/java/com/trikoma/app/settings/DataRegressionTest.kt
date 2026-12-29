package com.trikoma.app.settings

import com.trikoma.app.api.components.Ranges
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.components.TagList
import com.trikoma.app.api.enums.TagStatus
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.sources.eh.EhNetwork
import com.trikoma.app.sources.jm.JmWriteBody
import com.trikoma.app.ui.multisource.UnifiedFavoritesViewModel
import okhttp3.OkHttpClient
import com.sun.net.httpserver.HttpServer
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InterruptedIOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.atomic.AtomicInteger

class DataRegressionTest {
    @Test
    fun exactMatchAppliesNegativeConditionsEvenWithoutLocalMetadata() {
        val a = Tag("A", 1, 1, TagType.TAG, TagStatus.ACCEPTED)
        val x = Tag("X", 1, 2, TagType.TAG, TagStatus.AVOIDED)
        val gallery = TagList().apply { addTag(a) }
        val conditions = listOf(a, x)
        assertTrue(gallery.hasTags(conditions))
        assertTrue(gallery.hasTags(listOf(x)))
        gallery.addTag(x)
        assertFalse(gallery.hasTags(conditions))
        assertTrue(TagList.matchesIds(setOf(1), conditions))
        assertFalse(TagList.matchesIds(setOf(1, 2), listOf(x)))
        assertFalse(TagList.matchesIds(emptySet(), conditions))
        assertTrue(TagList.matchesIds(emptySet(), listOf(x)))
    }

    @Test
    fun uploadRangeMergesOnlyEqualUnitsAndValues() {
        val ranges = Ranges().apply {
            setFromDate(1)
            setFromDateUnit(Ranges.TimeUnit.DAY)
        }
        assertEquals("uploaded:>=1d", ranges.toQuery())
        ranges.setToDate(1)
        ranges.setToDateUnit(Ranges.TimeUnit.YEAR)
        assertEquals("uploaded:>=1d uploaded:<=1y", ranges.toQuery())
        ranges.setToDateUnit(Ranges.TimeUnit.DAY)
        assertEquals("uploaded:1d", ranges.toQuery())
    }

    @Test
    fun onlyRefreshWithinSameLoginCanBeRetried() {
        val token = AuthCredentials(AuthCredentials.Type.USER_TOKEN, "first")
        val next = AuthCredentials(AuthCredentials.Type.USER_TOKEN, "next")
        val sent = AuthStore.Snapshot(token, true, 1L)
        assertTrue(sent.canRetry(AuthStore.Snapshot(next, true, 1L)))
        assertFalse(sent.canRetry(AuthStore.Snapshot(null, false, 2L)))
        assertFalse(sent.canRetry(AuthStore.Snapshot(next, true, 3L)))
        assertFalse(sent.canRetry(AuthStore.Snapshot(token, false, 1L)))
    }

    @Test
    fun writesAreOneShotAndPreserveContent() {
        val body = JmWriteBody("payload".toRequestBody())
        val sink = Buffer()
        body.writeTo(sink)
        assertEquals("payload", sink.readUtf8())
        assertTrue(body.isOneShot())
    }

    @Test
    fun favoriteChangeInvalidatesWarmBucketsBeforeReentry() {
        val viewModel = UnifiedFavoritesViewModel()
        val all = viewModel.getNhBucket("")
        val search = viewModel.getNhBucket("q")
        assertSame(all, viewModel.getNhBucket(""))
        CloudFavoritesStore.notifyChanged()
        assertNotSame(all, viewModel.getNhBucket(""))
        assertNotSame(search, viewModel.getNhBucket("q"))
    }

    @Test
    fun writeIsNotReplayedWhenServerRequestsImmediateRetry() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val attempts = AtomicInteger()
        server.createContext("/") { exchange ->
            exchange.requestBody.use { it.readBytes() }
            attempts.incrementAndGet()
            exchange.responseHeaders.add("Retry-After", "0")
            exchange.sendResponseHeaders(503, -1)
            exchange.close()
        }
        server.start()
        try {
            val body = JmWriteBody("payload".toRequestBody())
            val request = Request.Builder().url("http://127.0.0.1:${server.address.port}/").post(body).build()
            val client = OkHttpClient.Builder().proxy(Proxy.NO_PROXY).build()
            client.newCall(request).execute().use { assertEquals(503, it.code) }
            assertEquals(1, attempts.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun limiterWaitsInBoundedStepsAndHonorsCancellation() {
        var elapsed = 0L
        val waits = mutableListOf<Long>()
        val bucket = EhNetwork.TokenBucket(1, 350L, { elapsed }) {
            waits.add(it)
            elapsed += it
        }
        bucket.acquire(80L) { false }
        bucket.acquire(80L) { false }
        assertTrue(elapsed in 350L..400L)
        assertTrue(waits.all { it <= 100L })
        assertThrows(InterruptedIOException::class.java) {
            bucket.acquire(80L) { elapsed >= 450L }
        }
        assertTrue(elapsed in 450L..500L)
    }

    @Test
    fun modernBackgroundTrimReleasesRebuildableCaches() {
        assertFalse(AppCacheRegistry.trimBackgroundCaches(20))
        assertTrue(AppCacheRegistry.trimBackgroundCaches(40))
        assertTrue(AppCacheRegistry.trimBackgroundCaches(60))
    }
}
