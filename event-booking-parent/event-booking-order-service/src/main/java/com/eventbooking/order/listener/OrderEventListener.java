package com.eventbooking.order.listener;

import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.payment.PaymentFailedEventDTO;
import com.eventbooking.api.payment.PaymentSucceededEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.order.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 订单服务消息消费者：支付事件与活动事件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_ORDER_PAYMENT)
    public void onPaymentMessage(Message message) {
        String messageId = resolveMessageId(message);
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("支付事件消息缺少 messageId");
        }
        if (EventMessageConstant.EVENT_PAYMENT_SUCCEEDED.equals(eventType)) {
            PaymentSucceededEventDTO event = readValue(message, PaymentSucceededEventDTO.class, messageId, eventType);
            orderService.handlePaymentSucceeded(messageId, event);
        } else if (EventMessageConstant.EVENT_PAYMENT_FAILED.equals(eventType)) {
            PaymentFailedEventDTO event = readValue(message, PaymentFailedEventDTO.class, messageId, eventType);
            orderService.handlePaymentFailed(messageId, event);
        } else {
            log.warn("忽略未知支付事件类型 eventType={} messageId={}", eventType, messageId);
        }
    }

    @RabbitListener(queues = EventMessageConstant.QUEUE_ORDER_CATALOG)
    public void onCatalogMessage(Message message) {
        String messageId = resolveMessageId(message);
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("活动事件消息缺少 messageId");
        }
        CatalogEventDTO event = readValue(message, CatalogEventDTO.class, messageId, eventType);
        orderService.handleCatalogEvent(messageId, eventType, event);
    }

    private String resolveMessageId(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = (String) message.getMessageProperties()
                    .getHeader(EventMessageConstant.HEADER_MESSAGE_ID);
        }
        return messageId;
    }

    private <T> T readValue(Message message, Class<T> type, String messageId, String eventType) {
        try {
            return objectMapper.readValue(message.getBody(), type);
        } catch (Exception e) {
            log.error("订单事件消息反序列化失败 messageId={} eventType={}", messageId, eventType, e);
            throw new IllegalArgumentException("订单事件消息格式非法", e);
        }
    }
}
