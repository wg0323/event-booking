package com.eventbooking.payment.gateway;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 适配器视角的支付单视图（避免适配器依赖持久层实体）。
 */
@Data
public class PaymentTransactionView {

    private String paymentNo;

    private String orderNo;

    private Long orderId;

    private String provider;

    private String providerPaymentId;

    private BigDecimal amount;

    private String currency;

    private String paymentStatus;
}
