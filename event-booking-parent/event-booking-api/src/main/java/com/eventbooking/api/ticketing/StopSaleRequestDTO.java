package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 活动停售请求（catalog 活动取消时通过 Seata AT 分支调用）。
 */
@Data
@Schema(description = "活动停售请求")
public class StopSaleRequestDTO {

    @Schema(description = "活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "活动版本号")
    private Integer eventVersion;
}
