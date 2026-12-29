package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 退款提交请求（order Saga → payment）。
 */
@Data
@Schema(description = "退款提交请求")
public class RefundSubmitDTO {

    @Schema(description = "退款单号（业务幂等键）")
    private String refundNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "退款金额（元）", type = "string")
    private BigDecimal amount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "退款原因编码")
    private String reasonCode;

    @Schema(description = "发起人标识（系统/运营账号）")
    private String requestedBy;
}
