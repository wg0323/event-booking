package com.eventbooking.framework.consume.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息消费去重记录。
 */
@Data
@TableName("consume_record")
public class ConsumeRecord {

    /** 主键 ID */
    @TableId
    private Long id;

    /** 消费组 */
    private String consumerGroup;

    /** 消息唯一 ID */
    private String messageId;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
