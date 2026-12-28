package com.eventbooking.subscription.subscription.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订阅提醒规则实体（subscription_rule）。
 */
@Data
@TableName("subscription_rule")
public class SubscriptionRule {

    /** 规则 ID（雪花） */
    @TableId
    private Long id;

    /** 订阅 ID */
    private Long subscriptionId;

    /** 规则编码：ON_SALE/STOCK_RETURN/EVENT_CHANGE/EVENT_CANCEL/EVENT_REMIND/ORGANIZER_NEW_EVENT */
    private String ruleCode;

    /** 提前分钟数（ON_SALE=15，EVENT_REMIND=60/1440，其余 0） */
    private Integer offsetMinutes;

    /** 是否启用：false-关闭，true-开启 */
    @TableField("is_enabled")
    private Boolean enabled;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
