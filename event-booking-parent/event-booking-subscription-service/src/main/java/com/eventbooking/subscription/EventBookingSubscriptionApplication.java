package com.eventbooking.subscription;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 订阅服务启动类。
 */
@EnableRabbit
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
@EnableFeignClients(basePackages = "com.eventbooking.api")
public class EventBookingSubscriptionApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingSubscriptionApplication.class, args);
    }
}
