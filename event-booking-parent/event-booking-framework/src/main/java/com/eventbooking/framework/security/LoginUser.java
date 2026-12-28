package com.eventbooking.framework.security;

import lombok.Getter;

import java.security.Principal;

/**
 * 登录用户主体，只来自 JWT 验签 + 在线会话校验结果。
 */
@Getter
public class LoginUser implements Principal {

    /** 用户 ID；内部服务 token 为 0 */
    private final Long userId;

    /** 在线会话 ID */
    private final String sid;

    /** 是否为内部服务 token */
    private final boolean internal;

    public LoginUser(Long userId, String sid, boolean internal) {
        this.userId = userId;
        this.sid = sid;
        this.internal = internal;
    }

    @Override
    public String getName() {
        return String.valueOf(userId);
    }
}
