package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 创建支付单结果。
 */
@Data
@Schema(description = "创建支付单结果")
public class PaymentCreateResultDTO {

    @Schema(description = "支付单号")
    private String paymentNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "支付渠道：WECHAT/ALIPAY")
    private String provider;

    @Schema(description = "支付状态：CREATED/PROCESSING/SUCCEEDED/FAILED")
    private String paymentStatus;

    @Schema(description = "支付金额（元）", type = "string")
    private BigDecimal amount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "渠道交易号")
    private String providerTradeNo;

    @Schema(description = "是否 Mock 支付渠道")
    private Boolean mock;

    @Schema(description = "客户端调起参数（不同渠道字段不同，客户端不解析密钥）")
    private Map<String, String> clientPayload;
}
