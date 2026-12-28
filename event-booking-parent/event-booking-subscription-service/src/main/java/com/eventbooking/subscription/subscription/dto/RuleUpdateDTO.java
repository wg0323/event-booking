package com.eventbooking.subscription.subscription.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 更新提醒规则请求。
 */
@Data
@Schema(description = "更新提醒规则请求")
public class RuleUpdateDTO {

    @Schema(description = "需要更新的规则列表")
    @NotEmpty(message = "规则列表不能为空")
    @Valid
    private List<RuleUpdateItem> rules;

    /**
     * 单条规则更新项。
     */
    @Data
    @Schema(description = "单条规则更新项")
    public static class RuleUpdateItem {

        @Schema(description = "规则编码：ON_SALE/STOCK_RETURN/EVENT_CHANGE/EVENT_CANCEL/EVENT_REMIND/ORGANIZER_NEW_EVENT")
        private String ruleCode;

        @Schema(description = "提前分钟数（与订阅当前规则匹配）：ON_SALE=15，EVENT_REMIND=60 或 1440，其余 0")
        private Integer offsetMinutes;

        @Schema(description = "是否启用；必开规则传 false 会被拒绝")
        private Boolean enabled;
    }
}
