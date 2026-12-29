package com.eventbooking.order;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 订单服务启动类（阶段 2：下单锁库存、支付发起、超时关单、退款 Saga 编排）。
 */
@EnableRabbit
@EnableScheduling
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
@EnableFeignClients(basePackages = "com.eventbooking.api")
public class EventBookingOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingOrderApplication.class, args);
    }
}
