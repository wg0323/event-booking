package com.eventbooking.framework.outbox.service.impl;

import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.outbox.entity.OutboxMessage;
import com.eventbooking.framework.outbox.mapper.OutboxMessageMapper;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 本地消息表写入实现。
 */
@Service
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    private final OutboxMessageMapper outboxMessageMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void append(String aggregateType, String aggregateId, String eventType, Object payload) {
        OutboxMessage message = new OutboxMessage();
        message.setAggregateType(aggregateType);
        message.setAggregateId(aggregateId);
        message.setEventType(eventType);
        message.setMessageId(UUID.randomUUID().toString());
        message.setPayload(toJson(payload));
        message.setMessageStatus("PENDING");
        message.setRetryCount(0);
        LocalDateTime now = TimeUtils.nowUtc();
        message.setNextRetryTime(now);
        message.setCreateTime(now);
        message.setUpdateTime(now);
        outboxMessageMapper.insert(message);
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Outbox 事件序列化失败", e);
        }
    }
}
