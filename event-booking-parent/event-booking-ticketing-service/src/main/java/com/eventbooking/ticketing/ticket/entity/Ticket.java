package com.eventbooking.ticketing.ticket.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 票券实体（ticket）。
 */
@Data
@TableName("ticket")
public class Ticket {

    /** 票券 ID（雪花） */
    @TableId
    private Long id;

    /** 可读票号 */
    private String ticketNo;

    /** Ed25519 签名票码（EB1.<payload>.<signature>） */
    private String ticketCode;

    /** 订单 ID */
    private Long orderId;

    /** 订单号 */
    private String orderNo;

    /** 订单项 ID */
    private Long orderItemId;

    /** 同一订单项内的票序号（从 1 开始） */
    private Integer ticketSeq;

    /** 活动 ID */
    private Long eventId;

    /** 票档 ID */
    private Long ticketTypeId;

    /** 持票人用户 ID */
    private Long userId;

    /** 票券状态：VALID-有效，USED-已使用，REFUNDED-已退款，VOID-已作废 */
    private String ticketStatus;

    /** 观演人姓名（阶段 4 实名启用） */
    private String attendeeName;

    /** 观演人证件类型（阶段 4 实名启用） */
    private String attendeeIdType;

    /** 观演人证件号密文（阶段 4 实名启用） */
    private String attendeeIdCipher;

    /** 签发时间（UTC） */
    private LocalDateTime issuedTime;

    /** 核销时间（UTC） */
    private LocalDateTime usedTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
