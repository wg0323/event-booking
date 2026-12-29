package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单预占查询结果。
 */
@Data
@Schema(description = "订单预占查询结果")
public class ReservationOrderDTO {

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "预占明细")
    private List<ReservationItemDTO> reservations;
}
