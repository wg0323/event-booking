package com.eventbooking.ticketing.reservation.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存预占实体（stock_reservation）。
 */
@Data
@TableName("stock_reservation")
public class StockReservation {

    /** 预占 ID（雪花） */
    @TableId
    private Long id;

    /** 预占单号 */
    private String reservationNo;

    /** 订单号 */
    private String orderNo;

    /** 订单 ID */
    private Long orderId;

    /** 订单项 ID */
    private Long orderItemId;

    /** 活动 ID */
    private Long eventId;

    /** 票档 ID */
    private Long ticketTypeId;

    /** 用户 ID */
    private Long userId;

    /** 预占数量 */
    private Integer quantity;

    /** 预占状态：RESERVED-已预留，CONFIRMED-已确认出票，RELEASED-已释放，REFUNDED-已退款 */
    private String reservationStatus;

    /** 退款是否回到可售池：0-否，1-是 */
    private Integer isStockReturned;

    /** 退款单号 */
    private String refundNo;

    /** 预占过期时间（UTC） */
    private LocalDateTime expireTime;

    /** 释放时间（UTC） */
    private LocalDateTime releasedTime;

    /** 确认时间（UTC） */
    private LocalDateTime confirmedTime;

    /** 退款作废时间（UTC） */
    private LocalDateTime refundedTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
