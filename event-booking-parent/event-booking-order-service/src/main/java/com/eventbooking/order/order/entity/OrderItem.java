package com.eventbooking.order.order.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细实体（order_item）。
 */
@Data
@TableName("order_item")
public class OrderItem {

    /** 订单项 ID（雪花） */
    @TableId
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 票档 ID */
    private Long ticketTypeId;

    /** 票档名称快照 */
    private String ticketTypeName;

    /** 购买数量 */
    private Integer quantity;

    /** 单价快照（元） */
    private BigDecimal unitAmount;

    /** 小计金额（元） */
    private BigDecimal subtotalAmount;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
