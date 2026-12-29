package com.eventbooking.subscription.config;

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
 * 订阅服务 RabbitMQ 拓扑：消费 catalog.event.* 事件。
 */
@Configuration
public class SubscriptionRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue subscriptionCatalogQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_SUBSCRIPTION_CATALOG)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue subscriptionTicketingQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_SUBSCRIPTION_TICKETING)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(EventMessageConstant.DEAD_QUEUE).build();
    }

    @Bean
    public Binding subscriptionTicketingBinding() {
        return BindingBuilder.bind(subscriptionTicketingQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_TICKETING_STOCK_RETURNED);
    }

    @Bean
    public Binding subscriptionCatalogBinding() {
        return BindingBuilder.bind(subscriptionCatalogQueue())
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
