package com.eventbooking.payment.refund.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录实体（refund_record）。
 */
@Data
@TableName("refund_record")
public class RefundRecord {

    /** 退款记录 ID（雪花） */
    @TableId
    private Long id;

    /** 退款单号（out_refund_no） */
    private String refundNo;

    /** 订单 ID */
    private Long orderId;

    /** 支付流水 ID */
    private Long paymentId;

    /** 退款金额（元） */
    private BigDecimal amount;

    /** 币种 */
    private String currency;

    /** 退款状态：PENDING-待提交，PROCESSING-处理中，SUCCEEDED-成功，FAILED-失败 */
    private String refundStatus;

    /** 退款原因编码 */
    private String reasonCode;

    /** 渠道退款单号 */
    private String providerRefundId;

    /** 发起人标识 */
    private String requestedBy;

    /** 完成时间（UTC） */
    private LocalDateTime finishedTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
