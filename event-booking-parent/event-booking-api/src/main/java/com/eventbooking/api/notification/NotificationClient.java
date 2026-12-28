package com.eventbooking.api.notification;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.eventbooking.api.notification.fallback.NotificationClientFallbackFactory;
import com.eventbooking.common.result.Result;

/**
 * 通知服务内部接口：事务邮件。
 */
@FeignClient(name = "event-booking-notification-service", path = "/internal/notifications",
        fallbackFactory = NotificationClientFallbackFactory.class)
public interface NotificationClient {

    @PostMapping("/email")
    Result<Void> sendEmail(@RequestBody EmailSendDTO dto);
}
