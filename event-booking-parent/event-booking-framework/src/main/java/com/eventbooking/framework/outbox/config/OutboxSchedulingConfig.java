package com.eventbooking.framework.outbox.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启用 Outbox 投递的服务开启定时任务（catalog / subscription）。
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "event-booking.outbox", name = "enabled", havingValue = "true")
public class OutboxSchedulingConfig {
}
