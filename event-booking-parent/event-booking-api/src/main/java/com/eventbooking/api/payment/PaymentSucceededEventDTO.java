package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付成功事件载荷（payment.payment.succeeded）。
 */
@Data
@Schema(description = "支付成功事件载荷")
public class PaymentSucceededEventDTO {

    @Schema(description = "支付单号")
    private String paymentNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "实付金额（元）", type = "string")
    private java.math.BigDecimal amount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "支付渠道：WECHAT/ALIPAY")
    private String provider;

    @Schema(description = "渠道交易号")
    private String providerPaymentId;

    @Schema(description = "支付成功时间（UTC）")
    private LocalDateTime paidTime;
}
