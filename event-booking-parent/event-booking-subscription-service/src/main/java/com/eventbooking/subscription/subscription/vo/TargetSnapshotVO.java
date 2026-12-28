package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订阅目标快照视图（由 catalog 只读接口补齐）。
 */
@Data
@Schema(description = "订阅目标快照视图")
public class TargetSnapshotVO {

    @Schema(description = "目标 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "目标类型：EVENT/ORGANIZER")
    private String targetType;

    @Schema(description = "标题（活动标题或主办方名称）")
    private String title;

    @Schema(description = "封面/头像预签名 URL")
    private String coverUrl;

    @Schema(description = "副标题（如场馆或简介摘要）")
    private String subtitle;

    @Schema(description = "开始时间（UTC）")
    private LocalDateTime startTime;

    @Schema(description = "结束时间（UTC）")
    private LocalDateTime endTime;

    @Schema(description = "开售时间（UTC）")
    private LocalDateTime saleStartTime;

    @Schema(description = "停售时间（UTC）")
    private LocalDateTime saleEndTime;

    @Schema(description = "城市编码")
    private String cityCode;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "活动状态")
    private String eventStatus;

    @Schema(description = "主办方名称")
    private String organizerName;

    @Schema(description = "主办方头像 URL")
    private String organizerAvatarUrl;

    @Schema(description = "主办方简介")
    private String organizerBio;
}
