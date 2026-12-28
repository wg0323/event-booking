package com.eventbooking.gateway.security;

import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.jwt.JwtClaims;
import com.eventbooking.common.jwt.JwtUtils;
import com.eventbooking.common.result.Result;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 网关全局过滤器：剥离不可信头、白名单放行、JWT 验签 + Redis 在线会话只读校验。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String SESSION_KEY_PREFIX = "auth:session:";
    private static final List<String> UNTRUSTED_HEADERS = List.of(
            "X-User-Id", "X-User-Name", "X-User-Roles", "X-Internal-Token", "X-Forwarded-Prefix");

    private final GatewaySecurityProperties properties;
    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher antPathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest sanitizedRequest = exchange.getRequest().mutate()
                .headers(headers -> UNTRUSTED_HEADERS.forEach(headers::remove))
                .build();
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();
        ServerHttpRequest request = sanitizedRequest;

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(sanitizedExchange);
        }
        if (isPublic(request)) {
            return chain.filter(sanitizedExchange);
        }
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return writeError(sanitizedExchange.getResponse(), ErrorCode.UNAUTHORIZED);
        }
        JwtClaims claims;
        try {
            claims = JwtUtils.parseToken(properties.getJwt().getSecret(), authorization.substring(7).trim());
        } catch (JwtException | IllegalArgumentException e) {
            return writeError(sanitizedExchange.getResponse(), ErrorCode.UNAUTHORIZED);
        }
        if (!JwtUtils.TOKEN_TYPE_ACCESS.equals(claims.getTokenType()) || claims.getSid() == null
                || claims.getUserId() == null) {
            return writeError(sanitizedExchange.getResponse(), ErrorCode.UNAUTHORIZED);
        }
        return redisTemplate.<String, String>opsForHash()
                .entries(SESSION_KEY_PREFIX + claims.getSid())
                .collectMap(Map.Entry::getKey, Map.Entry::getValue)
                .flatMap(entries -> {
                    if (isSessionValid(claims, entries)) {
                        return chain.filter(sanitizedExchange);
                    }
                    return writeError(sanitizedExchange.getResponse(), ErrorCode.UNAUTHORIZED);
                })
                .onErrorResume(error -> {
                    log.warn("网关校验在线会话时 Redis 不可用，按 fail-closed 返回 503", error);
                    return writeError(sanitizedExchange.getResponse(), ErrorCode.AUTH_SESSION_UNAVAILABLE);
                });
    }

    private boolean isSessionValid(JwtClaims claims, Map<String, String> entries) {
        if (entries.isEmpty()) {
            return false;
        }
        String userId = entries.get("userId");
        if (userId == null || !String.valueOf(claims.getUserId()).equals(userId)) {
            return false;
        }
        String expiresAt = entries.get("expiresAt");
        if (expiresAt != null) {
            try {
                long expireMillis = Long.parseLong(expiresAt);
                if (expireMillis > 0 && expireMillis < System.currentTimeMillis()) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return claims.getExpiration() == null || !new Date().after(claims.getExpiration());
    }

    private boolean isPublic(ServerHttpRequest request) {
        String method = request.getMethod() == null ? "" : request.getMethod().name();
        String path = request.getURI().getPath();
        for (String entry : properties.getPublicPaths()) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            String value = entry.trim();
            int spaceIndex = value.indexOf(' ');
            if (spaceIndex > 0) {
                String entryMethod = value.substring(0, spaceIndex).trim();
                String pattern = value.substring(spaceIndex + 1).trim();
                if (entryMethod.equalsIgnoreCase(method) && antPathMatcher.match(pattern, path)) {
                    return true;
                }
            } else if (antPathMatcher.match(value, path)) {
                return true;
            }
        }
        return false;
    }

    private Mono<Void> writeError(ServerHttpResponse response, ErrorCode errorCode) {
        response.setStatusCode(HttpStatus.valueOf(errorCode.getHttpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(Result.fail(errorCode.getCode(), errorCode.getMessage()));
        } catch (JsonProcessingException e) {
            bytes = ("{\"code\":\"" + errorCode.getCode() + "\"}").getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Flux.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
