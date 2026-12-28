package com.eventbooking.framework.security;

import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.jwt.JwtClaims;
import com.eventbooking.common.jwt.JwtUtils;
import com.eventbooking.common.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 业务服务安全过滤器：JWT 验签 + Redis 在线会话只读校验；失败 fail-closed。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** 在线会话 Redis key 前缀（auth 写入，其余只读） */
    public static final String SESSION_KEY_PREFIX = "auth:session:";

    private final SecurityProperties securityProperties;
    private final PermitAllMatcher permitAllMatcher;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        boolean publicPath = permitAllMatcher.matches(request);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authorization.substring(7).trim();
        JwtClaims claims;
        try {
            claims = JwtUtils.parseToken(securityProperties.getJwt().getSecret(), token);
        } catch (JwtException | IllegalArgumentException e) {
            if (publicPath) {
                filterChain.doFilter(request, response);
                return;
            }
            writeError(response, ErrorCode.UNAUTHORIZED);
            return;
        }

        if (JwtUtils.TOKEN_TYPE_INTERNAL.equals(claims.getTokenType())) {
            String uri = request.getRequestURI();
            if (uri != null && uri.startsWith("/internal/")) {
                authenticate(new LoginUser(0L, null, true));
                filterChain.doFilter(request, response);
                return;
            }
            if (publicPath) {
                filterChain.doFilter(request, response);
                return;
            }
            writeError(response, ErrorCode.UNAUTHORIZED);
            return;
        }

        if (!JwtUtils.TOKEN_TYPE_ACCESS.equals(claims.getTokenType()) || claims.getSid() == null
                || claims.getUserId() == null) {
            if (publicPath) {
                filterChain.doFilter(request, response);
                return;
            }
            writeError(response, ErrorCode.UNAUTHORIZED);
            return;
        }

        SessionState sessionState = checkSession(claims);
        if (sessionState == SessionState.UNAVAILABLE) {
            if (publicPath) {
                filterChain.doFilter(request, response);
                return;
            }
            writeError(response, ErrorCode.AUTH_SESSION_UNAVAILABLE);
            return;
        }
        if (sessionState != SessionState.VALID) {
            if (publicPath) {
                filterChain.doFilter(request, response);
                return;
            }
            writeError(response, ErrorCode.UNAUTHORIZED);
            return;
        }
        authenticate(new LoginUser(claims.getUserId(), claims.getSid(), false));
        filterChain.doFilter(request, response);
    }

    private SessionState checkSession(JwtClaims claims) {
        try {
            Map<Object, Object> entries = stringRedisTemplate.opsForHash()
                    .entries(SESSION_KEY_PREFIX + claims.getSid());
            if (entries == null || entries.isEmpty()) {
                return SessionState.MISSING;
            }
            Object userId = entries.get("userId");
            if (userId == null || !String.valueOf(claims.getUserId()).equals(String.valueOf(userId))) {
                return SessionState.MISSING;
            }
            Object expiresAt = entries.get("expiresAt");
            if (expiresAt != null) {
                long expireMillis = Long.parseLong(String.valueOf(expiresAt));
                if (expireMillis > 0 && expireMillis < System.currentTimeMillis()) {
                    return SessionState.MISSING;
                }
            }
            if (claims.getExpiration() != null && new Date().after(claims.getExpiration())) {
                return SessionState.MISSING;
            }
            return SessionState.VALID;
        } catch (Exception e) {
            log.warn("校验在线会话时 Redis 不可用，按 fail-closed 处理", e);
            return SessionState.UNAVAILABLE;
        }
    }

    private void authenticate(LoginUser loginUser) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void writeError(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.fail(errorCode.getCode(), errorCode.getMessage())));
    }

    private enum SessionState {
        VALID, MISSING, UNAVAILABLE
    }
}
