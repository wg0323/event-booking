package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存回流事件载荷（ticketing.stock.returned）。
 */
@Data
@Schema(description = "库存回流事件载荷")
public class StockReturnedEventDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "回流数量")
    private Integer quantity;

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "活动标题")
    private String eventTitle;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "活动开始时间（UTC）")
    private LocalDateTime startTime;

    @Schema(description = "回流时间（UTC）")
    private LocalDateTime returnedTime;
}
