package com.eventbooking.ticketing.sale.listener;

import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.ticketing.sale.service.EventSaleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 活动领域事件消费者：维护票务售卖投影与持票人变更/取消通知。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketingCatalogEventListener {

    private static final Set<String> SUPPORTED_EVENTS = Set.of(
            EventMessageConstant.EVENT_CATALOG_PUBLISHED,
            EventMessageConstant.EVENT_CATALOG_CHANGED,
            EventMessageConstant.EVENT_CATALOG_CANCELLED,
            EventMessageConstant.EVENT_CATALOG_ENDED);

    private final EventSaleService eventSaleService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_TICKETING_CATALOG)
    public void onMessage(Message message) {
        String messageId = resolveMessageId(message);
        String eventType = (String) message.getMessageProperties()
                .getHeader(EventMessageConstant.HEADER_EVENT_TYPE);
        if (eventType == null || !SUPPORTED_EVENTS.contains(eventType)) {
            log.warn("忽略未知活动事件类型 eventType={} messageId={}", eventType, messageId);
            return;
        }
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("活动事件消息缺少 messageId");
        }
        CatalogEventDTO event;
        try {
            event = objectMapper.readValue(message.getBody(), CatalogEventDTO.class);
        } catch (Exception e) {
            log.error("活动事件消息反序列化失败 messageId={} eventType={}", messageId, eventType, e);
            throw new IllegalArgumentException("活动事件消息格式非法", e);
        }
        eventSaleService.handleCatalogEvent(messageId, eventType, event);
    }

    private String resolveMessageId(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = (String) message.getMessageProperties()
                    .getHeader(EventMessageConstant.HEADER_MESSAGE_ID);
        }
        return messageId;
    }
}
