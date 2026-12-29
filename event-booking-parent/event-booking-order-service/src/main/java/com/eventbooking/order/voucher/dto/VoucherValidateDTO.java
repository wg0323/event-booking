package com.eventbooking.order.voucher.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 优惠码校验请求。
 */
@Data
@Schema(description = "优惠码校验请求")
public class VoucherValidateDTO {

    @Schema(description = "优惠码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "优惠码不能为空")
    private String code;

    @Schema(description = "活动 ID", requiredMode = Schema.RequiredMode.REQUIRED, type = "string")
    @NotNull(message = "活动 ID 不能为空")
    private Long eventId;

    @Schema(description = "订单票面总金额（元）", requiredMode = Schema.RequiredMode.REQUIRED, type = "string")
    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.00", message = "金额不能为负数")
    private BigDecimal amount;
}
