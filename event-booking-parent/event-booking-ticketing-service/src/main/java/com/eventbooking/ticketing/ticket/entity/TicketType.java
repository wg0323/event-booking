package com.eventbooking.ticketing.ticket.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 票档实体（ticket_type）。
 */
@Data
@TableName("ticket_type")
public class TicketType {

    /** 票档 ID（雪花） */
    @TableId
    private Long id;

    /** 活动 ID */
    private Long eventId;

    /** 票档名称，如早鸟票、普通票、VIP 票 */
    private String name;

    /** 票档说明 */
    private String description;

    /** 票面单价（元） */
    private BigDecimal priceAmount;

    /** 币种 ISO 4217 */
    private String currency;

    /** 总库存 */
    private Integer totalStock;

    /** 已售库存 */
    private Integer soldStock;

    /** 已锁定库存（预占） */
    private Integer lockedStock;

    /** 每单最少购买张数 */
    private Integer minPerOrder;

    /** 每单最多购买张数 */
    private Integer maxPerOrder;

    /** 售卖开始时间（UTC） */
    private LocalDateTime saleStartTime;

    /** 售卖结束时间（UTC） */
    private LocalDateTime saleEndTime;

    /** 票档状态：ACTIVE-启用，INACTIVE-停用 */
    private String ticketTypeStatus;

    /** 乐观版本号 */
    private Integer version;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
