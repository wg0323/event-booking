package com.eventbooking.payment.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Mock 通知发送请求（仅开发环境）。
 */
@Data
@Schema(description = "Mock 通知发送请求")
public class MockNotifyDTO {

    @Schema(description = "模拟结果：SUCCESS-支付成功，FAIL-支付失败，AMOUNT_MISMATCH-金额不符的成功通知", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "outcome 不能为空")
    private String outcome;

    @Schema(description = "可选：复用同一个通知事件 ID，用于验证重复通知幂等")
    private String eventId;
}
