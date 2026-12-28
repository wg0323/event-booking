package com.eventbooking.framework.config;

import com.baomidou.mybatisplus.core.incrementer.DefaultIdentifierGenerator;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 雪花 ID 生成器（实例级 workerId/datacenterId 由部署注入）。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public IdentifierGenerator identifierGenerator(
            @Value("${event-booking.snowflake.worker-id:0}") long workerId,
            @Value("${event-booking.snowflake.datacenter-id:0}") long datacenterId) {
        return new DefaultIdentifierGenerator(workerId, datacenterId);
    }
}
