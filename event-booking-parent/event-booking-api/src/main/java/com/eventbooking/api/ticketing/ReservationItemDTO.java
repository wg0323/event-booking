package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单条库存预占记录。
 */
@Data
@Schema(description = "单条库存预占记录")
public class ReservationItemDTO {

    @Schema(description = "预占单号")
    private String reservationNo;

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "数量")
    private Integer quantity;

    @Schema(description = "预占状态：RESERVED/CONFIRMED/RELEASED/REFUNDED")
    private String reservationStatus;

    @Schema(description = "过期时间（UTC）")
    private LocalDateTime expireTime;

    @Schema(description = "订单号")
    private String orderNo;
}
