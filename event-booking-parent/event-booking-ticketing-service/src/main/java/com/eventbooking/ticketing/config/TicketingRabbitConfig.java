package com.eventbooking.ticketing.config;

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
 * 票务服务 RabbitMQ 拓扑：消费订单事件与活动事件。
 */
@Configuration
public class TicketingRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue ticketingOrderQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_TICKETING_ORDER)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue ticketingCatalogQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_TICKETING_CATALOG)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(EventMessageConstant.DEAD_QUEUE).build();
    }

    @Bean
    public Binding ticketingOrderPaidBinding() {
        return BindingBuilder.bind(ticketingOrderQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_ORDER_PAID);
    }

    @Bean
    public Binding ticketingOrderClosedBinding() {
        return BindingBuilder.bind(ticketingOrderQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_ORDER_CLOSED);
    }

    @Bean
    public Binding ticketingCatalogBinding() {
        return BindingBuilder.bind(ticketingCatalogQueue())
                .to(eventExchange())
                .with("catalog.event.#");
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(EventMessageConstant.DEAD_ROUTING_KEY);
    }
}
