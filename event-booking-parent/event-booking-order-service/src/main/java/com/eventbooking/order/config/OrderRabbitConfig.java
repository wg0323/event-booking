package com.eventbooking.order.config;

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
 * 订单服务 RabbitMQ 拓扑：消费支付事件与活动事件。
 */
@Configuration
public class OrderRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue orderPaymentQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_ORDER_PAYMENT)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue orderCatalogQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_ORDER_CATALOG)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(EventMessageConstant.DEAD_QUEUE).build();
    }

    @Bean
    public Binding orderPaymentSucceededBinding() {
        return BindingBuilder.bind(orderPaymentQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_PAYMENT_SUCCEEDED);
    }

    @Bean
    public Binding orderPaymentFailedBinding() {
        return BindingBuilder.bind(orderPaymentQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_PAYMENT_FAILED);
    }

    @Bean
    public Binding orderCatalogBinding() {
        return BindingBuilder.bind(orderCatalogQueue())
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
