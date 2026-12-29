package com.eventbooking.api.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单支付成功事件载荷（order.order.paid）。
 */
@Data
@Schema(description = "订单支付成功事件载荷")
public class OrderPaidEventDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "主办方 ID", type = "string")
    private Long organizerId;

    @Schema(description = "主办方所属用户 ID", type = "string")
    private Long organizerUserId;

    @Schema(description = "支付金额（元）", type = "string")
    private BigDecimal paidAmount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "支付时间（UTC）")
    private LocalDateTime paidTime;
}
