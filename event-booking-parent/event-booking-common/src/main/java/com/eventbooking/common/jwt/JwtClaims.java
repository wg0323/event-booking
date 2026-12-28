package com.eventbooking.common.jwt;

import lombok.Data;

import java.util.Date;

/**
 * JWT 解析结果。
 */
@Data
public class JwtClaims {

    /** 用户 ID；内部服务 token 为 0 */
    private Long userId;

    /** 会话 ID；内部服务 token 为 null */
    private String sid;

    /** 令牌类型：access / refresh / internal */
    private String tokenType;

    /** JWT ID */
    private String jti;

    /** 过期时间 */
    private Date expiration;
}
