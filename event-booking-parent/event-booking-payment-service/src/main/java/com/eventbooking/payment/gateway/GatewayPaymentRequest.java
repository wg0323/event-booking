package com.eventbooking.payment.gateway;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 渠道下单请求（适配器入参）。
 */
@Data
public class GatewayPaymentRequest {

    /** 我方支付单号（out_trade_no） */
    private String paymentNo;

    /** 订单号 */
    private String orderNo;

    /** 用户 ID */
    private Long userId;

    /** 支付金额（元） */
    private BigDecimal amount;

    /** 币种 */
    private String currency;

    /** 商品描述 */
    private String description;

    /** 支付截止时间（UTC） */
    private LocalDateTime expireTime;
}
