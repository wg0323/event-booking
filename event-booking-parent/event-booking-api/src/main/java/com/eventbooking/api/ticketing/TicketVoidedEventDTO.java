package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 票券作废事件载荷（ticketing.ticket.voided）。
 */
@Data
@Schema(description = "票券作废事件载荷")
public class TicketVoidedEventDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "作废票券 ID 列表")
    private List<Long> ticketIds;

    @Schema(description = "作废时间（UTC）")
    private LocalDateTime voidedTime;
}
