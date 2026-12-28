package com.eventbooking.notification.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 未读通知数量视图。
 */
@Data
@Schema(description = "未读通知数量视图")
public class UnreadCountVO {

    @Schema(description = "未读通知数量", example = "3")
    private Integer unreadCount;
}
