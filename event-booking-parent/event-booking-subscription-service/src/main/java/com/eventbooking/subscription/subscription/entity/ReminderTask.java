package com.eventbooking.subscription.subscription.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订阅提醒任务实体（reminder_task）。
 */
@Data
@TableName("reminder_task")
public class ReminderTask {

    /** 提醒任务 ID（雪花） */
    @TableId
    private Long id;

    /** 订阅 ID */
    private Long subscriptionId;

    /** 用户 ID */
    private Long userId;

    /** 活动 ID */
    private Long eventId;

    /** 规则编码：ON_SALE/EVENT_REMIND/STOCK_RETURN */
    private String ruleCode;

    /** 提前分钟数 */
    private Integer offsetMinutes;

    /** 计划触发时间（UTC） */
    private LocalDateTime scheduledTime;

    /** 生成任务时的活动版本号 */
    private Integer eventVersion;

    /** 任务状态：PENDING-待发送，SENT-已发送，CANCELLED-已取消，SUPERSEDED-被新版本替换 */
    private String taskStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
