package com.eventbooking.catalog.review.listener;

import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.order.OrderRefundedEventDTO;
import com.eventbooking.catalog.review.service.ReviewEligibilityService;
import com.eventbooking.common.constant.EventMessageConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 订单事件消费者：维护评价资格投影。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogOrderEventListener {

    private final ReviewEligibilityService reviewEligibilityService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_CATALOG_ORDER)
    public void onMessage(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = (String) message.getMessageProperties()
                    .getHeader(EventMessageConstant.HEADER_MESSAGE_ID);
        }
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("订单事件消息缺少 messageId");
        }
        try {
            if (EventMessageConstant.EVENT_ORDER_PAID.equals(eventType)) {
                OrderPaidEventDTO event = objectMapper.readValue(message.getBody(), OrderPaidEventDTO.class);
                reviewEligibilityService.handleOrderPaid(messageId, event);
            } else if (EventMessageConstant.EVENT_ORDER_REFUNDED.equals(eventType)) {
                OrderRefundedEventDTO event = objectMapper.readValue(message.getBody(), OrderRefundedEventDTO.class);
                reviewEligibilityService.handleOrderRefunded(messageId, event);
            } else {
                log.warn("忽略未知订单事件类型 eventType={} messageId={}", eventType, messageId);
            }
        } catch (java.io.IOException e) {
            log.error("订单事件消息反序列化失败 messageId={} eventType={}", messageId, eventType, e);
            throw new IllegalArgumentException("订单事件消息格式非法", e);
        }
    }
}
