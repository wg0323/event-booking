package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 库存预占请求明细项（order → ticketing）。
 */
@Data
@Schema(description = "库存预占请求明细项")
public class ReserveItemDTO {

    @Schema(description = "订单项 ID", type = "string")
    private Long orderItemId;

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "购买数量")
    private Integer quantity;
}
