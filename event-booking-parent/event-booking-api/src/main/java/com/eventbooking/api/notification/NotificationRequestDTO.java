package com.eventbooking.api.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 通知请求事件载荷（notification.request.created）。
 */
@Data
@Schema(description = "通知请求事件载荷")
public class NotificationRequestDTO {

    @Schema(description = "接收用户 ID", type = "string")
    private Long userId;

    @Schema(description = "通知类型：ON_SALE/EVENT_REMIND/EVENT_CHANGE/EVENT_CANCEL/ORGANIZER_NEW_EVENT/STOCK_RETURN/ORDER_PAID/TICKET_ISSUED/REFUND_SUCCEEDED/REFUND_FAILED/ORGANIZER_NEW_BOOKING")
    private String notificationType;

    @Schema(description = "模板编码，与通知类型对应")
    private String templateCode;

    @Schema(description = "模板变量（eventTitle、organizerName 等）")
    private Map<String, String> variables;

    @Schema(description = "跳转目标类型：EVENT/ORGANIZER")
    private String targetType;

    @Schema(description = "跳转目标 ID", type = "string")
    private Long targetId;

    @Schema(description = "应用内相对路由，如 /events/{eventId}")
    private String routePath;

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "通知去重键，同一用户同 dedupeKey 只生成一条")
    private String dedupeKey;
}
