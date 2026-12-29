package com.eventbooking.order.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单展示 VO。
 */
@Data
@Schema(description = "订单信息")
public class OrderVO {

    @Schema(description = "订单 ID", type = "string")
    private Long id;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "对外订单状态：PENDING_PAYMENT/PAID/CLOSED/REFUNDING/REFUNDED")
    private String orderStatus;

    @Schema(description = "当前是否可发起支付：仅待支付且未过期时为 true")
    private Boolean canPay;

    @Schema(description = "关闭原因：PAY_TIMEOUT/USER_CANCEL/EVENT_CANCELLED/STOCK_UNAVAILABLE")
    private String closeReason;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "活动标题")
    private String eventTitle;

    @Schema(description = "活动封面 URL")
    private String coverUrl;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "活动开始时间（UTC）")
    private LocalDateTime startTime;

    @Schema(description = "活动结束时间（UTC）")
    private LocalDateTime endTime;

    @Schema(description = "订单明细")
    private List<OrderItemVO> items;

    @Schema(description = "票券总张数")
    private Integer itemCount;

    @Schema(description = "票面总金额（元）", type = "string")
    private BigDecimal totalAmount;

    @Schema(description = "优惠金额（元）", type = "string")
    private BigDecimal discountAmount;

    @Schema(description = "应付金额（元）", type = "string")
    private BigDecimal payableAmount;

    @Schema(description = "实付金额（元）", type = "string")
    private BigDecimal paidAmount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "使用的优惠码")
    private String voucherCode;

    @Schema(description = "支付截止时间（UTC）")
    private LocalDateTime expireTime;

    @Schema(description = "支付时间（UTC）")
    private LocalDateTime paidTime;

    @Schema(description = "关闭时间（UTC）")
    private LocalDateTime closedTime;

    @Schema(description = "下单时间（UTC）")
    private LocalDateTime createTime;
}
