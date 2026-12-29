package com.eventbooking.order.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发起支付请求。
 */
@Data
@Schema(description = "发起支付请求")
public class PayOrderDTO {

    @Schema(description = "支付渠道：WECHAT 或 ALIPAY", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "支付渠道不能为空")
    private String channel;
}
