package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付失败事件载荷（payment.payment.failed）。
 */
@Data
@Schema(description = "支付失败事件载荷")
public class PaymentFailedEventDTO {

    @Schema(description = "支付单号")
    private String paymentNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "失败编码")
    private String failureCode;

    @Schema(description = "失败时间（UTC）")
    private LocalDateTime failedTime;
}
