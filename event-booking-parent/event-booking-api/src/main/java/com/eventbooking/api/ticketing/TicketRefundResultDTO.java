package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 退款作废票券与库存回库结果。
 */
@Data
@Schema(description = "退款作废票券与库存回库结果")
public class TicketRefundResultDTO {

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "是否已完成作废处理")
    private Boolean processed;

    @Schema(description = "库存是否回补到可售池")
    private Boolean isStockReturned;

    @Schema(description = "作废完成时间（UTC）")
    private LocalDateTime refundedTime;
}
