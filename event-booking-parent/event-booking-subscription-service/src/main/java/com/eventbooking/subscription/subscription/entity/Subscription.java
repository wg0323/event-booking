package com.eventbooking.subscription.subscription.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订阅关系实体（subscription）。
 */
@Data
@TableName("subscription")
public class Subscription {

    /** 订阅 ID（雪花） */
    @TableId
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 订阅目标类型：EVENT-活动，ORGANIZER-主办方 */
    private String targetType;

    /** 订阅目标 ID */
    private Long targetId;

    /** 订阅状态：ACTIVE-生效，CANCELLED-已取消 */
    private String subscriptionStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
