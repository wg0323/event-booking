package com.eventbooking.notification;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 通知服务启动类。
 */
@EnableRabbit
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
public class EventBookingNotificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingNotificationApplication.class, args);
    }
}
