package com.eventbooking.framework.outbox.service;

/**
 * 本地消息表写入服务。
 */
public interface OutboxService {

    /**
     * 在当前本地事务中追加一条待投递事件。
     */
    void append(String aggregateType, String aggregateId, String eventType, Object payload);
}
