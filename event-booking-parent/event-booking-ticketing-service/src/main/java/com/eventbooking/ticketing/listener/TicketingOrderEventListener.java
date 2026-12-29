package com.eventbooking.ticketing.listener;

import com.eventbooking.api.order.OrderClosedEventDTO;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.ticketing.reservation.service.StockReservationService;
import com.eventbooking.ticketing.ticket.service.TicketIssueService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 订单领域事件消费者：order.order.paid 出票、order.order.closed 释放预占。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketingOrderEventListener {

    private final TicketIssueService ticketIssueService;
    private final StockReservationService stockReservationService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = EventMessageConstant.QUEUE_TICKETING_ORDER)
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
        if (EventMessageConstant.EVENT_ORDER_PAID.equals(eventType)) {
            OrderPaidEventDTO event = readValue(message, OrderPaidEventDTO.class, messageId, eventType);
            ticketIssueService.issueTickets(messageId, event);
        } else if (EventMessageConstant.EVENT_ORDER_CLOSED.equals(eventType)) {
            OrderClosedEventDTO event = readValue(message, OrderClosedEventDTO.class, messageId, eventType);
            stockReservationService.handleOrderClosed(messageId, event);
        } else {
            log.warn("忽略未知订单事件类型 eventType={} messageId={}", eventType, messageId);
        }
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
