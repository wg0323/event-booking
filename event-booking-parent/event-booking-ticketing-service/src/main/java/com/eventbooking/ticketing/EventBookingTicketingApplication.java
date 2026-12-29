package com.eventbooking.ticketing;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 票务服务启动类（阶段 2：票档配置、库存预占、出票、票券查询、退款作废与 AT 停售分支）。
 */
@EnableRabbit
@EnableScheduling
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
@EnableFeignClients(basePackages = "com.eventbooking.api")
public class EventBookingTicketingApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingTicketingApplication.class, args);
    }
}
