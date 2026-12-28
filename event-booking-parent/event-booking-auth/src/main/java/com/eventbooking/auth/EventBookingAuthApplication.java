package com.eventbooking.auth;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 认证服务启动类。
 */
@MapperScan(basePackages = "com.eventbooking", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.eventbooking")
@EnableFeignClients(basePackages = "com.eventbooking.api")
public class EventBookingAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBookingAuthApplication.class, args);
    }
}
