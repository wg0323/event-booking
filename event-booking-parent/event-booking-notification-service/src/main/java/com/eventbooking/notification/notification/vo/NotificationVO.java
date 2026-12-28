package com.eventbooking.notification.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知视图。
 */
@Data
@Schema(description = "站内通知视图")
public class NotificationVO {

    @Schema(description = "通知 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "通知类型", example = "EVENT_CHANGE")
    private String notificationType;

    @Schema(description = "模板编码", example = "EVENT_CHANGE")
    private String templateCode;

    @Schema(description = "通知标题")
    private String title;

    @Schema(description = "通知正文")
    private String content;

    @Schema(description = "跳转目标类型：EVENT/ORGANIZER")
    private String targetType;

    @Schema(description = "跳转目标 ID（字符串形式）", type = "string")
    private Long targetId;

    @Schema(description = "应用内相对路由", example = "/events/1920000000000000001")
    private String routePath;

    @Schema(description = "关联活动版本号")
    private Integer eventVersion;

    @Schema(description = "是否已读")
    private Boolean read;

    @Schema(description = "创建时间（UTC，ISO-8601）")
    private LocalDateTime createTime;

    @Schema(description = "已读时间（UTC，ISO-8601）")
    private LocalDateTime readTime;
}
