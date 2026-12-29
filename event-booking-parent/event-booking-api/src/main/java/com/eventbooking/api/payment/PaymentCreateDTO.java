package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 创建支付单请求（order → payment）。
 */
@Data
@Schema(description = "创建支付单请求")
public class PaymentCreateDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "支付金额（元）", type = "string")
    private BigDecimal amount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "支付渠道：WECHAT/ALIPAY")
    private String channel;

    @Schema(description = "幂等键（订单号 + 支付请求幂等键）")
    private String idempotencyKey;

    @Schema(description = "支付截止时间（UTC）")
    private LocalDateTime expireTime;
}
