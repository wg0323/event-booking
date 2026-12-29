package com.eventbooking.order.voucher.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠码核销实体（voucher_redemption）。
 */
@Data
@TableName("voucher_redemption")
public class VoucherRedemption {

    /** 核销记录 ID（雪花） */
    @TableId
    private Long id;

    /** 优惠码 ID */
    private Long voucherId;

    /** 用户 ID */
    private Long userId;

    /** 订单 ID */
    private Long orderId;

    /** 优惠金额（元） */
    private BigDecimal discountAmount;

    /** 核销状态：LOCKED-下单锁定，USED-支付已使用，RELEASED-已释放 */
    private String redemptionStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
