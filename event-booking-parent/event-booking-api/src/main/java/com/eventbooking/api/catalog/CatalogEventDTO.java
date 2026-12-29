package com.eventbooking.api.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动领域事件载荷（catalog.event.*）。
 */
@Data
@Schema(description = "活动领域事件载荷")
public class CatalogEventDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "主办方 ID", type = "string")
    private Long organizerId;

    @Schema(description = "主办方名称")
    private String organizerName;

    @Schema(description = "活动标题")
    private String title;

    @Schema(description = "分类编码")
    private String categoryCode;

    @Schema(description = "封面对象 key")
    private String coverObjectKey;

    @Schema(description = "开始时间（UTC）")
    private LocalDateTime startTime;

    @Schema(description = "结束时间（UTC）")
    private LocalDateTime endTime;

    @Schema(description = "开售时间（UTC）")
    private LocalDateTime saleStartTime;

    @Schema(description = "停售时间（UTC）")
    private LocalDateTime saleEndTime;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "场馆地址")
    private String address;

    @Schema(description = "城市编码")
    private String cityCode;

    @Schema(description = "活动状态：DRAFT/PUBLISHED/ENDED/CANCELLED")
    private String eventStatus;

    @Schema(description = "售卖模式：NORMAL/HOT_QUEUE")
    private String saleMode;

    @Schema(description = "取消原因")
    private String cancelReason;

    @Schema(description = "事件发生时间（UTC）")
    private LocalDateTime occurredTime;
}
