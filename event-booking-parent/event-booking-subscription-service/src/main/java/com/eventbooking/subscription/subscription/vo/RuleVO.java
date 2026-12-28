package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 订阅提醒规则视图。
 */
@Data
@Schema(description = "订阅提醒规则视图")
public class RuleVO {

    @Schema(description = "规则 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "规则编码：ON_SALE/STOCK_RETURN/EVENT_CHANGE/EVENT_CANCEL/EVENT_REMIND/ORGANIZER_NEW_EVENT")
    private String ruleCode;

    @Schema(description = "提前分钟数")
    private Integer offsetMinutes;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "是否必开规则（活动变更/活动取消不可关闭）")
    private Boolean mandatory;
}
