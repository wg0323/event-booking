package com.eventbooking.order.order.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体（ticket_order）。
 */
@Data
@TableName("ticket_order")
public class TicketOrder {

    /** 订单 ID（雪花） */
    @TableId
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 下单用户 ID */
    private Long userId;

    /** 活动 ID */
    private Long eventId;

    /** 主办方 ID */
    private Long organizerId;

    /** 主办方所属用户 ID */
    private Long organizerUserId;

    /** 内部订单状态：INIT/RESERVING/PENDING_PAYMENT/PAID/CLOSED/FAILED/REFUNDING/REFUNDED */
    private String orderStatus;

    /** 售卖模式：NORMAL/HOT */
    private String saleMode;

    /** 热库存 hold 标识（阶段 4） */
    private String holdId;

    /** 票券总张数 */
    private Integer itemCount;

    /** 票面总金额（元） */
    private BigDecimal totalAmount;

    /** 优惠金额（元） */
    private BigDecimal discountAmount;

    /** 应付金额（元） */
    private BigDecimal payableAmount;

    /** 实付金额（元） */
    private BigDecimal paidAmount;

    /** 支付成功的支付单号 */
    private String paidPaymentNo;

    /** 币种 */
    private String currency;

    /** 使用的优惠码 ID */
    private Long voucherId;

    /** 使用的优惠码 */
    private String voucherCode;

    /** 下单幂等键 */
    private String idempotencyKey;

    /** 支付截止时间（UTC） */
    private LocalDateTime expireTime;

    /** 支付成功时间（UTC） */
    private LocalDateTime paidTime;

    /** 关闭时间（UTC） */
    private LocalDateTime closedTime;

    /** 关闭原因 */
    private String closeReason;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
