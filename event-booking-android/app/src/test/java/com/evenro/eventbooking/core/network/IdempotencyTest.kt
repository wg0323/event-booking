package com.evenro.eventbooking.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class IdempotencyTest {
    @Test
    fun `content digest matches SHA-256 base64 format for empty body`() {
        assertEquals(
            "sha-256=:47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=:",
            ContentDigest.sha256(ByteArray(0)),
        )
    }

    @Test
    fun `content digest matches spec for json payload`() {
        val payload = """{"displayName":"Lin","email":"lin@example.com"}""".toByteArray(Charsets.UTF_8)
        val expected = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(payload))
        val digest = ContentDigest.sha256(payload)
        assertTrue(digest.startsWith("sha-256=:"))
        assertTrue(digest.endsWith(":"))
        assertEquals("sha-256=:$expected:", digest)
    }

    @Test
    fun `idempotency headers are required for POST PUT PATCH only`() {
        assertTrue(IdempotencyPolicy.requiresIdempotencyHeaders("POST"))
        assertTrue(IdempotencyPolicy.requiresIdempotencyHeaders("put"))
        assertTrue(IdempotencyPolicy.requiresIdempotencyHeaders("PATCH"))
        assertFalse(IdempotencyPolicy.requiresIdempotencyHeaders("GET"))
        assertFalse(IdempotencyPolicy.requiresIdempotencyHeaders("DELETE"))
        assertFalse(IdempotencyPolicy.requiresIdempotencyHeaders("HEAD"))
    }

    @Test
    fun `auth header is only attached to authenticated endpoints`() {
        assertTrue(IdempotencyPolicy.shouldAttachAuth("/api/catalog/events"))
        assertTrue(IdempotencyPolicy.shouldAttachAuth("/api/subscription/subscriptions/EVENT/e1"))
        assertTrue(IdempotencyPolicy.shouldAttachAuth("/auth/logout"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/login"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/register"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/email-verifications"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/email-verifications/verify"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/password-reset/request"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/password-reset/confirm"))
        assertFalse(IdempotencyPolicy.shouldAttachAuth("/auth/refresh"))
    }

    @Test
    fun `session expiry is triggered only for non auth endpoints`() {
        assertTrue(IdempotencyPolicy.shouldExpireSession("/api/user/users/me"))
        assertTrue(IdempotencyPolicy.shouldExpireSession("/api/notification/notifications"))
        assertFalse(IdempotencyPolicy.shouldExpireSession("/auth/login"))
        assertFalse(IdempotencyPolicy.shouldExpireSession("/auth/logout"))
        assertFalse(IdempotencyPolicy.shouldExpireSession("/auth/password-reset/confirm"))
    }

    @Test
    fun `idempotency key validation enforces length and charset`() {
        assertTrue(IdempotencyPolicy.isValidIdempotencyKey("550e8400-e29b-41d4-a716-446655440000"))
        assertTrue(IdempotencyPolicy.isValidIdempotencyKey("abc_123-XYZ"))
        assertFalse(IdempotencyPolicy.isValidIdempotencyKey("short"))
        assertFalse(IdempotencyPolicy.isValidIdempotencyKey("a".repeat(129)))
        assertFalse(IdempotencyPolicy.isValidIdempotencyKey("has space 123"))
        assertFalse(IdempotencyPolicy.isValidIdempotencyKey("slash/notallowed"))
    }
}
