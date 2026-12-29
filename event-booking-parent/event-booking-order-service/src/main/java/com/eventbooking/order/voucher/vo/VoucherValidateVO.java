package com.eventbooking.order.voucher.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 优惠码校验结果 VO。
 */
@Data
@Schema(description = "优惠码校验结果")
public class VoucherValidateVO {

    @Schema(description = "是否可用")
    private Boolean valid;

    @Schema(description = "优惠码")
    private String code;

    @Schema(description = "优惠码名称")
    private String name;

    @Schema(description = "优惠类型：FIXED/PERCENT")
    private String discountType;

    @Schema(description = "优惠值", type = "string")
    private BigDecimal discountValue;

    @Schema(description = "预计优惠金额（元）", type = "string")
    private BigDecimal discountAmount;

    @Schema(description = "最低消费门槛（元）", type = "string")
    private BigDecimal minSpendAmount;

    @Schema(description = "不可用原因")
    private String message;
}
