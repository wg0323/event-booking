package com.eventbooking.framework.feign;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;

/**
 * Feign 错误解码：下游业务错误码透传，5xx 转统一远程失败码。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class FeignErrorConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public ErrorDecoder feignErrorDecoder() {
        return (methodKey, response) -> {
            int status = response.status();
            String code = null;
            String message = null;
            if (response.body() != null) {
                try (InputStream body = response.body().asInputStream()) {
                    Result<?> result = objectMapper.readValue(body, Result.class);
                    if (result != null) {
                        code = result.getCode();
                        message = result.getMessage();
                    }
                } catch (IOException e) {
                    log.warn("解析下游错误响应失败 methodKey={} status={}", methodKey, status);
                }
            }
            if (status >= 400 && status < 500) {
                if (code == null) {
                    code = ErrorCode.REMOTE_SERVICE_ERROR.getCode();
                }
                if (message == null || message.isBlank()) {
                    message = "下游返回业务错误: " + methodKey;
                }
                return new BizException(code, message, status);
            }
            log.warn("下游服务异常 methodKey={} status={} bodyCode={}", methodKey, status, code);
            return new BizException(ErrorCode.REMOTE_SERVICE_ERROR);
        };
    }
}
