package com.eventbooking.catalog.config;

import com.eventbooking.common.constant.EventMessageConstant;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 活动目录事件交换机声明。
 */
@Configuration
public class CatalogRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }
}
