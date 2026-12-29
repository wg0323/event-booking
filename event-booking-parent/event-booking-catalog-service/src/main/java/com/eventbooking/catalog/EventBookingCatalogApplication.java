package com.eventbooking.catalog;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 活动目录服务启动类。
 */
@EnableRabbit
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
@EnableFeignClients(basePackages = "com.eventbooking.api")
public class EventBookingCatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingCatalogApplication.class, args);
    }
}
