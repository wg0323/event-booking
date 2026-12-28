package com.eventbooking.notification.notification.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知实体（notification）。
 */
@Data
@TableName("notification")
public class Notification {

    /** 通知 ID（雪花） */
    @TableId
    private Long id;

    /** 接收用户 ID */
    private Long userId;

    /** 通知类型：ON_SALE/EVENT_REMIND/EVENT_CHANGE/EVENT_CANCEL/ORGANIZER_NEW_EVENT/STOCK_RETURN 等 */
    private String notificationType;

    /** 模板编码 */
    private String templateCode;

    /** 通知标题 */
    private String title;

    /** 通知正文 */
    private String content;

    /** 跳转目标类型：EVENT/ORGANIZER */
    private String targetType;

    /** 跳转目标 ID */
    private Long targetId;

    /** 应用内相对路由，如 /events/{eventId} */
    private String routePath;

    /** 关联活动版本号 */
    private Integer eventVersion;

    /** 去重键，同一用户同一去重键仅生成一条 */
    private String dedupeKey;

    /** 是否已读：false-未读，true-已读 */
    @TableField("is_read")
    private Boolean readFlag;

    /** 已读时间（UTC） */
    private LocalDateTime readTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
