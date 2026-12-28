package com.eventbooking.framework.outbox.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 本地消息表（Outbox）实体。
 */
@Data
@TableName("outbox_message")
public class OutboxMessage {

    /** 主键 ID */
    @TableId
    private Long id;

    /** 聚合类型，如 EVENT / NOTIFICATION */
    private String aggregateType;

    /** 聚合 ID */
    private String aggregateId;

    /** 事件类型，如 catalog.event.changed */
    private String eventType;

    /** 消息唯一 ID（投递幂等键） */
    private String messageId;

    /** 事件载荷 JSON */
    private String payload;

    /** 消息状态：PENDING/SENDING/SENT/FAILED */
    private String messageStatus;

    /** 已重试次数 */
    private Integer retryCount;

    /** 下次重试时间 */
    private LocalDateTime nextRetryTime;

    /** 认领实例标识 */
    private String lockOwner;

    /** 认领租约到期时间 */
    private LocalDateTime lockUntil;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
