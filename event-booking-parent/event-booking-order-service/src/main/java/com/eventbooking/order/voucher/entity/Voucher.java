package com.eventbooking.order.voucher.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠码实体（voucher）。
 */
@Data
@TableName("voucher")
public class Voucher {

    /** 优惠码 ID（雪花） */
    @TableId
    private Long id;

    /** 优惠码 */
    private String code;

    /** 优惠码名称 */
    private String name;

    /** 优惠类型：FIXED-立减固定金额，PERCENT-折扣比例 */
    private String discountType;

    /** 优惠值（FIXED 为金额，PERCENT 为百分比 1-99） */
    private BigDecimal discountValue;

    /** 最低消费门槛（元） */
    private BigDecimal minSpendAmount;

    /** 最高优惠金额（元） */
    private BigDecimal maxDiscountAmount;

    /** 适用活动 ID（NULL 为全场通用） */
    private Long scopeEventId;

    /** 全局总配额 */
    private Integer totalQuota;

    /** 已锁定/已核销数量 */
    private Integer usedCount;

    /** 每用户限用次数 */
    private Integer perUserLimit;

    /** 有效期开始（UTC） */
    private LocalDateTime validFrom;

    /** 有效期结束（UTC） */
    private LocalDateTime validTo;

    /** 状态：ACTIVE-启用，INACTIVE-停用 */
    private String voucherStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
