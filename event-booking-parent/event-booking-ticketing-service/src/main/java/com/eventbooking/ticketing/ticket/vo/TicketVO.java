package com.eventbooking.ticketing.ticket.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 票券展示 VO。
 */
@Data
@Schema(description = "票券信息")
public class TicketVO {

    @Schema(description = "票券 ID", type = "string")
    private Long id;

    @Schema(description = "可读票号")
    private String ticketNo;

    @Schema(description = "Ed25519 签名票码，客户端渲染二维码并叠加动态水印")
    private String ticketCode;

    @Schema(description = "订单 ID", type = "string")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "票档 ID", type = "string")
    private Long ticketTypeId;

    @Schema(description = "票档名称")
    private String ticketTypeName;

    @Schema(description = "票券状态：VALID/USED/REFUNDED/VOID")
    private String ticketStatus;

    @Schema(description = "活动标题")
    private String eventTitle;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "活动开始时间（UTC）")
    private LocalDateTime startTime;

    @Schema(description = "活动结束时间（UTC）")
    private LocalDateTime endTime;

    @Schema(description = "活动封面 URL")
    private String coverUrl;

    @Schema(description = "观演人姓名（阶段 4 实名启用时返回）")
    private String attendeeName;

    @Schema(description = "签发时间（UTC）")
    private LocalDateTime issuedTime;

    @Schema(description = "核销时间（UTC）")
    private LocalDateTime usedTime;
}
