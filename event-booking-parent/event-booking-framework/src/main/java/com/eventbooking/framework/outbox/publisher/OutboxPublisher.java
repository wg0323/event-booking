package com.eventbooking.framework.outbox.publisher;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.framework.outbox.entity.OutboxMessage;
import com.eventbooking.framework.outbox.mapper.OutboxMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Outbox 投递任务：条件认领、RabbitMQ confirm、失败退避重试、超限 FAILED。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.outbox", name = "enabled", havingValue = "true")
public class OutboxPublisher {

    private static final int MAX_RETRY = 10;

    private final OutboxMessageMapper outboxMessageMapper;
    private final RabbitTemplate rabbitTemplate;

    @Value("${spring.application.name:event-booking-service}")
    private String applicationName;

    @Value("${event-booking.outbox.confirm-timeout-seconds:5}")
    private long confirmTimeoutSeconds;

    @Value("${event-booking.outbox.lock-seconds:60}")
    private long lockSeconds;

    private String instanceId;

    @Scheduled(fixedDelayString = "${event-booking.outbox.poll-interval-ms:1500}")
    public void publishPending() {
        LocalDateTime now = TimeUtils.nowUtc();
        List<OutboxMessage> candidates = outboxMessageMapper.selectList(new QueryWrapper<OutboxMessage>()
                .and(wrapper -> wrapper
                        .nested(p -> p.eq("message_status", "PENDING").le("next_retry_time", now))
                        .or(x -> x.eq("message_status", "SENDING").lt("lock_until", now)))
                .orderByAsc("next_retry_time")
                .last("LIMIT 20"));
        for (OutboxMessage message : candidates) {
            if (!claim(message, now)) {
                continue;
            }
            publish(message);
        }
    }

    private boolean claim(OutboxMessage message, LocalDateTime now) {
        LocalDateTime lockUntil = now.plusSeconds(lockSeconds);
        UpdateWrapper<OutboxMessage> wrapper = new UpdateWrapper<OutboxMessage>()
                .eq("id", message.getId())
                .set("message_status", "SENDING")
                .set("lock_owner", currentInstanceId())
                .set("lock_until", lockUntil)
                .set("update_time", now);
        if ("PENDING".equals(message.getMessageStatus())) {
            wrapper.eq("message_status", "PENDING").le("next_retry_time", now);
        } else {
            wrapper.eq("message_status", "SENDING").lt("lock_until", now);
        }
        return outboxMessageMapper.update(null, wrapper) > 0;
    }

    private void publish(OutboxMessage message) {
        CorrelationData correlationData = new CorrelationData(message.getMessageId());
        try {
            rabbitTemplate.convertAndSend(EventMessageConstant.EXCHANGE, message.getEventType(),
                    message.getPayload(), rabbitMessage -> {
                        MessageProperties properties = rabbitMessage.getMessageProperties();
                        properties.setMessageId(message.getMessageId());
                        properties.setHeader(EventMessageConstant.HEADER_MESSAGE_ID, message.getMessageId());
                        properties.setHeader(EventMessageConstant.HEADER_EVENT_TYPE, message.getEventType());
                        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                        properties.setContentEncoding("UTF-8");
                        return rabbitMessage;
                    }, correlationData);
            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(confirmTimeoutSeconds, TimeUnit.SECONDS);
            if (confirm != null && confirm.isAck()) {
                markSent(message.getId());
                return;
            }
            String reason = confirm == null ? "no confirm" : confirm.getReason();
            log.warn("Outbox 消息投递未被确认 messageId={} eventType={} reason={}",
                    message.getMessageId(), message.getEventType(), reason);
            markRetry(message, "pub confirm not ack");
        } catch (Exception e) {
            log.warn("Outbox 消息投递异常 messageId={} eventType={}",
                    message.getMessageId(), message.getEventType(), e);
            markRetry(message, e.getMessage());
        }
    }

    private void markSent(Long id) {
        LocalDateTime now = TimeUtils.nowUtc();
        outboxMessageMapper.update(null, new UpdateWrapper<OutboxMessage>()
                .eq("id", id)
                .set("message_status", "SENT")
                .set("lock_owner", null)
                .set("lock_until", null)
                .set("update_time", now));
    }

    private void markRetry(OutboxMessage message, String reason) {
        LocalDateTime now = TimeUtils.nowUtc();
        int retryCount = message.getRetryCount() == null ? 0 : message.getRetryCount();
        int nextRetryCount = retryCount + 1;
        UpdateWrapper<OutboxMessage> wrapper = new UpdateWrapper<OutboxMessage>()
                .eq("id", message.getId())
                .eq("message_status", "SENDING")
                .set("retry_count", nextRetryCount)
                .set("lock_owner", null)
                .set("lock_until", null)
                .set("update_time", now);
        if (nextRetryCount >= MAX_RETRY) {
            wrapper.set("message_status", "FAILED");
            log.error("Outbox 消息重试超限进入 FAILED messageId={} eventType={} reason={}",
                    message.getMessageId(), message.getEventType(), reason);
        } else {
            long backoffSeconds = Math.min(60L, 1L << Math.min(nextRetryCount, 6));
            wrapper.set("message_status", "PENDING")
                    .set("next_retry_time", now.plusSeconds(backoffSeconds));
        }
        outboxMessageMapper.update(null, wrapper);
    }

    private String currentInstanceId() {
        if (instanceId == null) {
            instanceId = applicationName + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return instanceId;
    }
}
