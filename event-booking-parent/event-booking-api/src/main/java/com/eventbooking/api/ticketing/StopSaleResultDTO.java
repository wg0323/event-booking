package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 活动停售结果。
 */
@Data
@Schema(description = "活动停售结果")
public class StopSaleResultDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "是否已停售")
    private Boolean stopped;
}
