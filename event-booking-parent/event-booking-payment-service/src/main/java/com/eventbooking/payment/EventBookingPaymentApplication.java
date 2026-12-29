package com.eventbooking.payment;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 支付服务启动类（阶段 2：支付单、Mock 渠道、验签通知、退款与查单补偿）。
 */
@EnableScheduling
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
public class EventBookingPaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingPaymentApplication.class, args);
    }
}
