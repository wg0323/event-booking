package com.eventbooking.payment.gateway;

import lombok.Data;

/**
 * 验签并归一化后的渠道通知。
 */
@Data
public class VerifiedNotification {

    /** 渠道：WECHAT/ALIPAY */
    private String provider;

    /** 渠道通知唯一 ID（去重键） */
    private String providerEventId;

    /** 归一化事件类型：PAYMENT_SUCCESS/PAYMENT_FAILED/REFUND_SUCCESS/REFUND_FAILED */
    private String eventType;

    /** 我方支付单号 */
    private String paymentNo;

    /** 我方退款单号（退款通知） */
    private String refundNo;

    /** 渠道交易号 */
    private String providerPaymentId;

    /** 渠道退款单号 */
    private String providerRefundId;

    /** 通知金额（元） */
    private java.math.BigDecimal amount;

    /** 币种 */
    private String currency;

    /** 事件发生时间（UTC） */
    private java.time.LocalDateTime occurredTime;

    /** 原始通知报文 */
    private String rawPayload;
}
