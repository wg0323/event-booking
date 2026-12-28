package com.eventbooking.ticketing;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 票务服务启动类（阶段 1 仅启用票档配置与只读摘要）。
 */
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
public class EventBookingTicketingApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingTicketingApplication.class, args);
    }
}
