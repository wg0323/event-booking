package com.eventbooking.order.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 发起支付响应 VO。
 */
@Data
@Schema(description = "发起支付响应")
public class PayVO {

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "支付单号")
    private String paymentNo;

    @Schema(description = "支付渠道：WECHAT/ALIPAY")
    private String channel;

    @Schema(description = "支付单状态：CREATED/PROCESSING/SUCCEEDED/FAILED")
    private String paymentStatus;

    @Schema(description = "支付金额（元）", type = "string")
    private BigDecimal amount;

    @Schema(description = "是否 Mock 支付渠道")
    private Boolean mock;

    @Schema(description = "客户端调起参数（Mock 模式用于调试收银台，真实渠道为 SDK 参数）")
    private Map<String, String> payParams;

    @Schema(description = "支付截止时间（UTC）")
    private LocalDateTime expireTime;
}
