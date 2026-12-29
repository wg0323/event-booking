package com.eventbooking.payment.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Mock 渠道内部状态设置请求（仅开发环境，用于验证主动查单补偿）。
 */
@Data
@Schema(description = "Mock 渠道内部状态设置请求")
public class MockStateDTO {

    @Schema(description = "渠道内部支付状态：SUCCESS 或 FAIL", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "state 不能为空")
    private String state;
}
