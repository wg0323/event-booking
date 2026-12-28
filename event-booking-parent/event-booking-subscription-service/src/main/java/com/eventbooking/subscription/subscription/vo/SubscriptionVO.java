package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订阅视图。
 */
@Data
@Schema(description = "订阅视图")
public class SubscriptionVO {

    @Schema(description = "订阅 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "目标类型：EVENT/ORGANIZER")
    private String targetType;

    @Schema(description = "目标 ID（字符串形式）", type = "string")
    private Long targetId;

    @Schema(description = "订阅状态：ACTIVE/CANCELLED")
    private String subscriptionStatus;

    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;

    @Schema(description = "目标快照；目录服务不可用时为 null")
    private TargetSnapshotVO target;

    @Schema(description = "提醒规则列表")
    private List<RuleVO> rules;
}
