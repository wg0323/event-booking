package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存预占请求（order → ticketing，Try / 补预留复用）。
 */
@Data
@Schema(description = "库存预占请求")
public class ReserveRequestDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "预占过期时间（UTC），应为订单支付截止时间加宽限")
    private LocalDateTime expireTime;

    @Schema(description = "预占明细项")
    private List<ReserveItemDTO> items;
}
