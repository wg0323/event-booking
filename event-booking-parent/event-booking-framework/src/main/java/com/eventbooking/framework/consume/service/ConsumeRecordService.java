package com.eventbooking.framework.consume.service;

/**
 * 消息消费去重服务。
 */
public interface ConsumeRecordService {

    /**
     * 尝试登记一条消息消费；已消费过返回 false。需在业务同一本地事务中调用。
     */
    boolean tryConsume(String consumerGroup, String messageId);
}
