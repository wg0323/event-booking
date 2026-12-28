package com.eventbooking.api.notification.fallback;

import com.eventbooking.api.notification.EmailSendDTO;
import com.eventbooking.api.notification.NotificationClient;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 通知服务降级：显式返回失败，禁止吞异常当成功。
 */
@Slf4j
@Component
public class NotificationClientFallbackFactory implements FallbackFactory<NotificationClient> {

    @Override
    public NotificationClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new NotificationClient() {
            @Override
            public Result<Void> sendEmail(EmailSendDTO dto) {
                log.warn("notification-service 发送邮件降级 requestId={} to={}",
                        dto == null ? null : dto.getRequestId(), dto == null ? null : dto.getTo(), cause);
                return Result.fail(ErrorCode.EMAIL_SEND_FAILED.getCode(), ErrorCode.EMAIL_SEND_FAILED.getMessage());
            }
        };
    }
}
