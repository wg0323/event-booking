package com.eventbooking.common.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 生成与验签工具，网关与业务服务共用同一套密钥与 claim 结构。
 */
public final class JwtUtils {

    public static final String CLAIM_SID = "sid";
    public static final String CLAIM_TOKEN_TYPE = "tokenType";
    public static final String TOKEN_TYPE_ACCESS = "access";
    public static final String TOKEN_TYPE_REFRESH = "refresh";
    public static final String TOKEN_TYPE_INTERNAL = "internal";

    private JwtUtils() {
    }

    public static String createAccessToken(String secret, Long userId, String sid, Duration ttl) {
        return createToken(secret, userId, sid, TOKEN_TYPE_ACCESS, ttl);
    }

    public static String createRefreshToken(String secret, Long userId, String sid, Duration ttl) {
        return createToken(secret, userId, sid, TOKEN_TYPE_REFRESH, ttl);
    }

    public static String createInternalToken(String secret, Duration ttl) {
        return createToken(secret, 0L, null, TOKEN_TYPE_INTERNAL, ttl);
    }

    public static String createToken(String secret, Long userId, String sid, String tokenType, Duration ttl) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + ttl.toMillis());
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_SID, sid)
                .claim(CLAIM_TOKEN_TYPE, tokenType)
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey(secret))
                .compact();
    }

    /**
     * 验签并解析 token；签名错误、过期等抛出 JwtException。
     */
    public static JwtClaims parseToken(String secret, String token) {
        Claims payload = Jwts.parser()
                .verifyWith(secretKey(secret))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        JwtClaims claims = new JwtClaims();
        claims.setUserId(Long.valueOf(payload.getSubject()));
        claims.setSid(payload.get(CLAIM_SID, String.class));
        claims.setTokenType(payload.get(CLAIM_TOKEN_TYPE, String.class));
        claims.setJti(payload.getId());
        claims.setExpiration(payload.getExpiration());
        return claims;
    }

    private static SecretKey secretKey(String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
