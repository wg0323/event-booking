package com.eventbooking.api.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款结果。
 */
@Data
@Schema(description = "退款结果")
public class RefundResultDTO {

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "退款金额（元）", type = "string")
    private BigDecimal amount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "退款状态：PENDING/PROCESSING/SUCCEEDED/FAILED")
    private String refundStatus;

    @Schema(description = "渠道退款单号")
    private String providerRefundId;

    @Schema(description = "完成时间（UTC）")
    private LocalDateTime finishedTime;
}
