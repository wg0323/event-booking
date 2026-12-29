package com.eventbooking.api.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单关闭事件载荷（order.order.closed）。
 */
@Data
@Schema(description = "订单关闭事件载荷")
public class OrderClosedEventDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "关闭原因：PAY_TIMEOUT/USER_CANCEL/EVENT_CANCELLED/STOCK_UNAVAILABLE")
    private String closeReason;

    @Schema(description = "关闭时间（UTC）")
    private LocalDateTime closedTime;
}
