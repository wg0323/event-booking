package com.eventbooking.subscription.subscription.listener;

import com.eventbooking.api.ticketing.StockReturnedEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.subscription.subscription.service.SubscriptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 票务库存回流事件消费者：向开启 STOCK_RETURN 规则的订阅用户发回流通知请求。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketingStockReturnedListener {

    private final SubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_SUBSCRIPTION_TICKETING)
    public void onMessage(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = (String) message.getMessageProperties()
                    .getHeader(EventMessageConstant.HEADER_MESSAGE_ID);
        }
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (!EventMessageConstant.EVENT_TICKETING_STOCK_RETURNED.equals(eventType)) {
            log.warn("忽略未知票务事件类型 eventType={} messageId={}", eventType, messageId);
            return;
        }
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("票务事件消息缺少 messageId");
        }
        StockReturnedEventDTO event;
        try {
            event = objectMapper.readValue(message.getBody(), StockReturnedEventDTO.class);
        } catch (Exception e) {
            log.error("库存回流事件反序列化失败 messageId={}", messageId, e);
            throw new IllegalArgumentException("库存回流事件消息格式非法", e);
        }
        subscriptionService.handleStockReturnedEvent(messageId, event);
    }
}
