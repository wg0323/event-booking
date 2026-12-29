package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 出票完成事件载荷（ticketing.ticket.issued）。
 */
@Data
@Schema(description = "出票完成事件载荷")
public class TicketIssuedEventDTO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "出票数量")
    private Integer quantity;

    @Schema(description = "票券 ID 列表")
    private List<Long> ticketIds;

    @Schema(description = "出票时间（UTC）")
    private LocalDateTime issuedTime;
}
