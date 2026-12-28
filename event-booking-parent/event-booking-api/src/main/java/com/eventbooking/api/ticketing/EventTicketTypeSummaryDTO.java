package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单个活动的票档摘要。
 */
@Data
@Schema(description = "单个活动的票档摘要")
public class EventTicketTypeSummaryDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "币种 ISO 4217", example = "CNY")
    private String currency;

    @Schema(description = "最低票价（字符串金额）", example = "128.00", type = "string")
    private BigDecimal minPrice;

    @Schema(description = "最高票价（字符串金额）", example = "580.00", type = "string")
    private BigDecimal maxPrice;

    @Schema(description = "启用中的票档列表")
    private List<TicketTypeBriefDTO> ticketTypes;
}
