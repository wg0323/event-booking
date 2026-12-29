package com.eventbooking.order.config;

import io.seata.saga.engine.StateMachineEngine;
import io.seata.saga.engine.config.DbStateMachineConfig;
import io.seata.saga.engine.impl.ProcessCtrlStateMachineEngine;
import io.seata.saga.rm.StateMachineEngineHolder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Seata Saga 状态机配置：DB 持久化状态机定义/实例/状态日志，随服务资源加载 orderRefundSaga。
 * 使用 io.seata 兼容包以与 Seata RM 的 SagaResourceManager / StateMachineEngineHolder 保持同一类空间。
 */
@Configuration
public class SagaConfig {

    @Bean(initMethod = "afterPropertiesSet", destroyMethod = "destroy")
    public DbStateMachineConfig dbStateMachineConfig(
            DataSource dataSource,
            @Value("${spring.application.name:event-booking-order-service}") String applicationId,
            @Value("${seata.tx-service-group:event_booking_tx_group}") String txServiceGroup,
            @Value("${event-booking.order.saga-tenant-id:0001}") String tenantId,
            @Value("${event-booking.order.saga-resource:classpath*:statelang/*.json}") String resourcePattern) {
        DbStateMachineConfig config = new DbStateMachineConfig();
        config.setDataSource(dataSource);
        config.setApplicationId(applicationId);
        config.setTxServiceGroup(txServiceGroup);
        config.setTablePrefix("seata_");
        config.setDbType("mysql");
        config.setDefaultTenantId(tenantId);
        config.setResources(new String[]{resourcePattern});
        config.setEnableAsync(false);
        return config;
    }

    @Bean
    public StateMachineEngine stateMachineEngine(DbStateMachineConfig dbStateMachineConfig) {
        ProcessCtrlStateMachineEngine engine = new ProcessCtrlStateMachineEngine();
        engine.setStateMachineConfig(dbStateMachineConfig);
        // 注册到 Seata RM 持有器：TC 分支提交/回滚时通过它继续推进 Saga 状态机（含补偿）
        StateMachineEngineHolder.setStateMachineEngine(engine);
        return engine;
    }
}
