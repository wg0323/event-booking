package com.eventbooking.order.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 开发环境运营退款请求。
 */
@Data
@Schema(description = "开发环境运营全额退款请求")
public class DevRefundDTO {

    @Schema(description = "退款原因编码，默认 OPS_REFUND")
    @Size(max = 64, message = "退款原因编码不能超过 64 个字符")
    private String reasonCode;
}
