package com.eventbooking.notification.notification.listener;

import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.notification.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 通知请求事件消费者（notification.request.created）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequestListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_NOTIFICATION_REQUEST)
    public void onMessage(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = (String) message.getMessageProperties()
                    .getHeader(EventMessageConstant.HEADER_MESSAGE_ID);
        }
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (!EventMessageConstant.EVENT_NOTIFICATION_REQUEST.equals(eventType)) {
            log.warn("忽略未知事件类型 eventType={} messageId={}", eventType, messageId);
            return;
        }
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("通知请求消息缺少 messageId");
        }
        NotificationRequestDTO request;
        try {
            request = objectMapper.readValue(message.getBody(), NotificationRequestDTO.class);
        } catch (Exception e) {
            log.error("通知请求消息反序列化失败 messageId={}", messageId, e);
            throw new IllegalArgumentException("通知请求消息格式非法", e);
        }
        notificationService.consumeNotificationRequest(messageId, request);
    }
}
