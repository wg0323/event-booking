package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 已预占明细（价格快照来自 ticketing 票档）。
 */
@Data
@Schema(description = "已预占明细")
public class ReservedItemDTO {

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "票档名称快照")
    private String ticketTypeName;

    @Schema(description = "单价快照", type = "string")
    private BigDecimal unitAmount;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "小计金额", type = "string")
    private BigDecimal subtotalAmount;

    @Schema(description = "预占单号")
    private String reservationNo;
}
