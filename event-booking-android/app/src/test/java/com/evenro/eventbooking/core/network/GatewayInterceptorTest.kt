package com.evenro.eventbooking.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class GatewayInterceptorTest {
    private lateinit var server: MockWebServer
    private val unauthorizedCount = AtomicInteger(0)

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        unauthorizedCount.set(0)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(token: String? = "access-token-1"): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(
            GatewayInterceptor(
                tokenProvider = { token },
                onUnauthorized = { unauthorizedCount.incrementAndGet() },
                idempotencyKeyFactory = { "fixed-idempotency-key-0001" },
            ),
        )
        .build()

    @Test
    fun `post write request gets auth idempotency and content digest without breaking body`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val bodyText = """{"email":"lin@example.com","password":"evenro2026"}"""
        val bodyBytes = bodyText.toByteArray(Charsets.UTF_8)
        val request = Request.Builder()
            .url(server.url("/api/subscription/subscriptions/EVENT/e1"))
            .post(bodyBytes.toRequestBody("application/json".toMediaType()))
            .build()
        client().newCall(request).execute().use { response ->
            assertEquals(200, response.code)
        }
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("Bearer access-token-1", recorded.getHeader("Authorization"))
        assertEquals("fixed-idempotency-key-0001", recorded.getHeader("Idempotency-Key"))
        assertEquals(ContentDigest.sha256(bodyBytes), recorded.getHeader("Content-Digest"))
        assertEquals(bodyText, recorded.body.readUtf8())
    }

    @Test
    fun `patch request content digest uses raw body bytes`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val bodyText = """{"rules":[{"ruleCode":"ON_SALE","offsetMinutes":15,"enabled":true}]}"""
        val request = Request.Builder()
            .url(server.url("/api/subscription/subscriptions/sub-1/rules"))
            .patch(bodyText.toRequestBody("application/json".toMediaType()))
            .build()
        client().newCall(request).execute().close()
        val recorded = server.takeRequest()
        assertEquals("PATCH", recorded.method)
        assertEquals(ContentDigest.sha256(bodyText.toByteArray(Charsets.UTF_8)), recorded.getHeader("Content-Digest"))
        assertEquals("fixed-idempotency-key-0001", recorded.getHeader("Idempotency-Key"))
        assertEquals(bodyText, recorded.body.readUtf8())
    }

    @Test
    fun `get request keeps auth header without idempotency headers`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val request = Request.Builder().url(server.url("/api/catalog/events?limit=10")).get().build()
        client().newCall(request).execute().close()
        val recorded = server.takeRequest()
        assertEquals("Bearer access-token-1", recorded.getHeader("Authorization"))
        assertNull(recorded.getHeader("Idempotency-Key"))
        assertNull(recorded.getHeader("Content-Digest"))
    }

    @Test
    fun `delete request does not require idempotency headers`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val request = Request.Builder().url(server.url("/api/subscription/subscriptions/EVENT/e1")).delete().build()
        client().newCall(request).execute().close()
        val recorded = server.takeRequest()
        assertEquals("DELETE", recorded.method)
        assertEquals("Bearer access-token-1", recorded.getHeader("Authorization"))
        assertNull(recorded.getHeader("Idempotency-Key"))
    }

    @Test
    fun `anonymous auth endpoints do not receive stale bearer token`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val request = Request.Builder()
            .url(server.url("/auth/login"))
            .post("""{"email":"lin@example.com"}""".toRequestBody("application/json".toMediaType()))
            .build()
        client(token = "stale-token").newCall(request).execute().close()
        val recorded = server.takeRequest()
        assertNull(recorded.getHeader("Authorization"))
        // 认证类 POST 也带幂等头（无害）
        assertNotNull(recorded.getHeader("Idempotency-Key"))
        assertNotNull(recorded.getHeader("Content-Digest"))
    }

    @Test
    fun `no token means no auth header`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"code":"OK"}"""))
        val request = Request.Builder().url(server.url("/api/catalog/events")).get().build()
        client(token = null).newCall(request).execute().close()
        val recorded = server.takeRequest()
        assertNull(recorded.getHeader("Authorization"))
    }

    @Test
    fun `business 401 with token notifies session expiry once`() {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"code":"UNAUTHORIZED","message":"expired"}"""))
        val request = Request.Builder().url(server.url("/api/user/users/me")).get().build()
        client().newCall(request).execute().use { response ->
            assertEquals(401, response.code)
        }
        assertEquals(1, unauthorizedCount.get())
    }

    @Test
    fun `auth login 401 does not trigger session expiry`() {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"code":"AUTH_INVALID_CREDENTIALS"}"""))
        val request = Request.Builder()
            .url(server.url("/auth/login"))
            .post("""{"email":"lin@example.com","password":"bad"}""".toRequestBody("application/json".toMediaType()))
            .build()
        client(token = "stale-token").newCall(request).execute().use { response ->
            assertEquals(401, response.code)
        }
        assertEquals(0, unauthorizedCount.get())
        assertTrue(server.requestCount == 1)
    }
}
