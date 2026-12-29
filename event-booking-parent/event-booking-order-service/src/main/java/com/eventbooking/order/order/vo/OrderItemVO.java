package com.eventbooking.order.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单明细展示 VO。
 */
@Data
@Schema(description = "订单明细")
public class OrderItemVO {

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "票档名称")
    private String ticketTypeName;

    @Schema(description = "购买数量")
    private Integer quantity;

    @Schema(description = "单价（元）", type = "string")
    private BigDecimal unitAmount;

    @Schema(description = "小计金额（元）", type = "string")
    private BigDecimal subtotalAmount;
}
