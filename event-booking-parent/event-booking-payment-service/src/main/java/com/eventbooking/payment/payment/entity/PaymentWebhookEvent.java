package com.eventbooking.payment.payment.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付渠道通知接收记录实体（payment_webhook_event）。
 */
@Data
@TableName("payment_webhook_event")
public class PaymentWebhookEvent {

    /** 主键 ID（雪花） */
    @TableId
    private Long id;

    /** 支付渠道：WECHAT/ALIPAY */
    private String provider;

    /** 渠道通知事件 ID */
    private String providerEventId;

    /** 通知事件类型：PAYMENT_SUCCESS/PAYMENT_FAILED/REFUND_SUCCESS/REFUND_FAILED */
    private String eventType;

    /** 原始通知报文 */
    private String payload;

    /** 处理状态：RECEIVED-已接收，PROCESSED-已处理，IGNORED-已忽略，FAILED-处理失败 */
    private String processStatus;

    /** 失败原因 */
    private String errorMessage;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
