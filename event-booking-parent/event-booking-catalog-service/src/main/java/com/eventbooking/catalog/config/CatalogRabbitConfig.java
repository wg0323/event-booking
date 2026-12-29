package com.eventbooking.catalog.config;

import com.eventbooking.common.constant.EventMessageConstant;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 活动目录事件交换机与订单事件消费队列声明。
 */
@Configuration
public class CatalogRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue catalogOrderQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_CATALOG_ORDER)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(EventMessageConstant.DEAD_QUEUE).build();
    }

    @Bean
    public Binding catalogOrderPaidBinding() {
        return BindingBuilder.bind(catalogOrderQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_ORDER_PAID);
    }

    @Bean
    public Binding catalogOrderRefundedBinding() {
        return BindingBuilder.bind(catalogOrderQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_ORDER_REFUNDED);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(EventMessageConstant.DEAD_ROUTING_KEY);
    }
}
