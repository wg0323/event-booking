package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存预占结果。
 */
@Data
@Schema(description = "库存预占结果")
public class ReserveResultDTO {

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "合计金额（未扣优惠）", type = "string")
    private BigDecimal totalAmount;

    @Schema(description = "预占明细")
    private List<ReservedItemDTO> items;
}
