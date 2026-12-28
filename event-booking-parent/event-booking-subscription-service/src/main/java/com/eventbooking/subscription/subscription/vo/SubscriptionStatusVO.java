package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订阅状态视图。
 */
@Data
@Schema(description = "订阅状态视图")
public class SubscriptionStatusVO {

    @Schema(description = "是否已订阅（仅生效中的订阅为 true）")
    private Boolean subscribed;

    @Schema(description = "订阅 ID（字符串形式），未订阅时为 null", type = "string")
    private Long subscriptionId;

    @Schema(description = "提醒规则列表；未订阅时为空数组")
    private List<RuleVO> rules;
}
