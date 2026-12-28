package com.eventbooking.common.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilsTest {

    private static final String SECRET = "unit-test-secret-key-must-be-at-least-32-bytes-long";

    @Test
    void should_parse_user_claims_when_create_access_token() {
        String token = JwtUtils.createAccessToken(SECRET, 1900000000000000001L, "sid-1",
                Duration.ofMinutes(15));

        JwtClaims claims = JwtUtils.parseToken(SECRET, token);

        assertEquals(1900000000000000001L, claims.getUserId());
        assertEquals("sid-1", claims.getSid());
        assertEquals(JwtUtils.TOKEN_TYPE_ACCESS, claims.getTokenType());
        assertNotNull(claims.getExpiration());
        assertNotNull(claims.getJti());
    }

    @Test
    void should_parse_internal_claims_when_create_internal_token() {
        String token = JwtUtils.createInternalToken(SECRET, Duration.ofSeconds(60));

        JwtClaims claims = JwtUtils.parseToken(SECRET, token);

        assertEquals(0L, claims.getUserId());
        assertNull(claims.getSid());
        assertEquals(JwtUtils.TOKEN_TYPE_INTERNAL, claims.getTokenType());
    }

    @Test
    void should_throw_expired_exception_when_token_expired() {
        String token = JwtUtils.createAccessToken(SECRET, 1L, "sid", Duration.ofSeconds(-5));

        assertThrows(ExpiredJwtException.class, () -> JwtUtils.parseToken(SECRET, token));
    }

    @Test
    void should_throw_jwt_exception_when_signature_or_secret_wrong() {
        String token = JwtUtils.createAccessToken(SECRET, 1L, "sid", Duration.ofMinutes(5));
        String anotherSecret = "another-unit-test-secret-key-at-least-32-bytes-long";

        assertThrows(JwtException.class, () -> JwtUtils.parseToken(anotherSecret, token));
        assertThrows(IllegalArgumentException.class, () -> JwtUtils.createInternalToken("short", Duration.ofSeconds(5)));
    }
}
