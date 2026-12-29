package com.eventbooking.order.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 创建订单请求。
 */
@Data
@Schema(description = "创建订单请求")
public class CreateOrderDTO {

    @Schema(description = "活动 ID", requiredMode = Schema.RequiredMode.REQUIRED, type = "string")
    @NotNull(message = "活动 ID 不能为空")
    private Long eventId;

    @Schema(description = "票档与数量明细", requiredMode = Schema.RequiredMode.REQUIRED)
    @Valid
    @NotEmpty(message = "订单明细不能为空")
    private List<OrderItemCreateDTO> items;

    @Schema(description = "优惠码（可选）")
    private String voucherCode;
}
