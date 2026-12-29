package com.eventbooking.api.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单退款完成事件载荷（order.order.refunded）。
 */
@Data
@Schema(description = "订单退款完成事件载荷")
public class OrderRefundedEventDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "退款金额（元）", type = "string")
    private BigDecimal refundAmount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "退款完成时间（UTC）")
    private LocalDateTime refundedTime;
}
