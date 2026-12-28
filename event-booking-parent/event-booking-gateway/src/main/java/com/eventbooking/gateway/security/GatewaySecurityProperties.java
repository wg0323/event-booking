package com.eventbooking.gateway.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关白名单与 JWT 配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "security")
public class GatewaySecurityProperties {

    /** 公开路径白名单，格式 "METHOD /path/**" 或 "/path/**" */
    private List<String> publicPaths = new ArrayList<>();

    /** JWT 配置 */
    private Jwt jwt = new Jwt();

    @Data
    public static class Jwt {

        /** 签名密钥（与业务服务共用） */
        private String secret;
    }
}
