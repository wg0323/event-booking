package com.eventbooking.framework.feign;

import com.eventbooking.common.jwt.JwtUtils;
import com.eventbooking.framework.security.SecurityProperties;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.List;

/**
 * Feign 公共配置：透传用户凭证/幂等头，后台任务回退为内部服务 token。
 */
@Configuration
@RequiredArgsConstructor
public class FeignHeaderConfig {

    private static final List<String> PASS_HEADERS =
            List.of("Authorization", "Idempotency-Key", "Content-Digest");

    private final SecurityProperties securityProperties;

    @Bean
    public RequestInterceptor feignHeaderInterceptor() {
        return (RequestTemplate template) -> {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            String authorization = null;
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                for (String name : PASS_HEADERS) {
                    String value = request.getHeader(name);
                    if (StringUtils.hasText(value)) {
                        template.header(name, value);
                        if ("Authorization".equals(name)) {
                            authorization = value;
                        }
                    }
                }
            }
            if (!StringUtils.hasText(authorization)) {
                String internalToken = JwtUtils.createInternalToken(
                        securityProperties.getJwt().getSecret(),
                        Duration.ofSeconds(securityProperties.getJwt().getInternalTtlSeconds()));
                template.header("Authorization", "Bearer " + internalToken);
            }
        };
    }
}
