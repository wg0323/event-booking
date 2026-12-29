package com.eventbooking.api.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动快照（供订阅、提醒、列表补齐的只读视图）。
 */
@Data
@Schema(description = "活动快照")
public class EventSnapshotDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long id;

    @Schema(description = "活动标题")
    private String title;

    @Schema(description = "活动介绍")
    private String description;

    @Schema(description = "分类编码")
    private String categoryCode;

    @Schema(description = "封面对象 key")
    private String coverObjectKey;

    @Schema(description = "封面预签名 URL")
    private String coverUrl;

    @Schema(description = "主办方 ID", type = "string")
    private Long organizerId;

    @Schema(description = "主办方所属用户 ID", type = "string")
    private Long organizerUserId;

    @Schema(description = "主办方名称")
    private String organizerName;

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

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "取消原因")
    private String cancelReason;
}
