package com.eventbooking.payment.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Mock 退款行为设置请求（仅开发环境）。
 */
@Data
@Schema(description = "Mock 退款行为设置请求")
public class MockRefundBehaviorDTO {

    @Schema(description = "订单 ID，不传则对全部订单生效", type = "string")
    private Long orderId;

    @Schema(description = "退款行为：SUCCEED-立即成功，ALWAYS_FAIL-始终失败，SLOW_SUCCESS-首次查询后成功", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "mode 不能为空")
    private String mode;
}
