package com.eventbooking.notification.config;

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
 * 通知服务 RabbitMQ 拓扑：事件交换机、通知请求队列、死信交换机与死信队列。
 */
@Configuration
public class NotificationRabbitConfig {

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(EventMessageConstant.DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue notificationRequestQueue() {
        return QueueBuilder.durable(EventMessageConstant.QUEUE_NOTIFICATION_REQUEST)
                .withArgument("x-dead-letter-exchange", EventMessageConstant.DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", EventMessageConstant.DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(EventMessageConstant.DEAD_QUEUE).build();
    }

    @Bean
    public Binding notificationRequestBinding() {
        return BindingBuilder.bind(notificationRequestQueue())
                .to(eventExchange())
                .with(EventMessageConstant.EVENT_NOTIFICATION_REQUEST);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(EventMessageConstant.DEAD_ROUTING_KEY);
    }
}
