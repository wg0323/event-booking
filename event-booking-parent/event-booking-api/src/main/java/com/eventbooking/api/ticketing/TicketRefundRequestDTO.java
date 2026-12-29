package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 退款作废票券与库存回库请求（order Saga → ticketing）。
 */
@Data
@Schema(description = "退款作废票券与库存回库请求")
public class TicketRefundRequestDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "退款单号")
    private String refundNo;
}
