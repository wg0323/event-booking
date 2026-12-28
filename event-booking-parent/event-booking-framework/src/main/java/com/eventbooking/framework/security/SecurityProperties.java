package com.eventbooking.framework.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 安全白名单与 JWT 配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "security")
public class SecurityProperties {

    /** 白名单条目，格式 "METHOD /path/**" 或 "/path/**" */
    private List<String> permitAll = new ArrayList<>();

    /** JWT 配置 */
    private Jwt jwt = new Jwt();

    @Data
    public static class Jwt {

        /** 签名密钥（HS256，至少 32 字节），必须由环境变量注入 */
        private String secret;

        /** access token 有效期（分钟） */
        private long accessTtlMinutes = 15;

        /** refresh token 有效期（天） */
        private long refreshTtlDays = 30;

        /** 内部服务 token 有效期（秒） */
        private long internalTtlSeconds = 60;
    }
}
