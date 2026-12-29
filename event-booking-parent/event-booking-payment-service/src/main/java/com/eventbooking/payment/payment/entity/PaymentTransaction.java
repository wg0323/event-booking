package com.eventbooking.payment.payment.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水实体（payment_transaction）。
 */
@Data
@TableName("payment_transaction")
public class PaymentTransaction {

    /** 支付流水 ID（雪花） */
    @TableId
    private Long id;

    /** 支付单号（out_trade_no） */
    private String paymentNo;

    /** 订单 ID */
    private Long orderId;

    /** 订单号 */
    private String orderNo;

    /** 用户 ID */
    private Long userId;

    /** 支付渠道：WECHAT/ALIPAY */
    private String provider;

    /** 渠道交易号 */
    private String providerPaymentId;

    /** 支付金额（元） */
    private BigDecimal amount;

    /** 币种 */
    private String currency;

    /** 支付状态：CREATED-已创建，PROCESSING-处理中，SUCCEEDED-成功，FAILED-失败，REFUNDED-已退款 */
    private String paymentStatus;

    /** 失败编码 */
    private String failureCode;

    /** 创建支付单幂等键 */
    private String idempotencyKey;

    /** 客户端调起参数 JSON */
    private String clientPayload;

    /** 支付截止时间（UTC） */
    private LocalDateTime expireTime;

    /** 支付成功时间（UTC） */
    private LocalDateTime paidTime;

    /** 已成功退款金额（元） */
    private BigDecimal refundedAmount;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
