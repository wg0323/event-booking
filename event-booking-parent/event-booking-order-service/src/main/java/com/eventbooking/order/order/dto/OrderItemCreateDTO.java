package com.eventbooking.order.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 下单明细项请求。
 */
@Data
@Schema(description = "下单明细项")
public class OrderItemCreateDTO {

    @Schema(description = "票档 ID", requiredMode = Schema.RequiredMode.REQUIRED, type = "string")
    @NotNull(message = "票档 ID 不能为空")
    private Long ticketTypeId;

    @Schema(description = "购买数量", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量至少为 1")
    private Integer quantity;
}
