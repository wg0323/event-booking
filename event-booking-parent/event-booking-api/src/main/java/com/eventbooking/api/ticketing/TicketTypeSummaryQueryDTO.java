package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量票档摘要查询请求。
 */
@Data
@Schema(description = "批量票档摘要查询请求")
public class TicketTypeSummaryQueryDTO {

    @Schema(description = "活动 ID 列表", type = "array")
    private List<Long> eventIds;
}
