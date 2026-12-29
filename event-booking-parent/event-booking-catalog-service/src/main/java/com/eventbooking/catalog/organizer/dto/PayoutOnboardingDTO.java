package com.eventbooking.catalog.organizer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 收款账户开通请求（阶段 2 Mock 模式直接置为 ACTIVE）。
 */
@Data
@Schema(description = "收款账户开通请求")
public class PayoutOnboardingDTO {

    @Schema(description = "收款渠道：WECHAT 或 ALIPAY", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "收款渠道不能为空")
    private String provider;
}
