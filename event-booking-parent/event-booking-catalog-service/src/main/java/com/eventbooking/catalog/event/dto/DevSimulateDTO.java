package com.eventbooking.catalog.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开发环境业务动作模拟请求（dev-only）。
 */
@Data
@Schema(description = "开发环境业务动作模拟请求")
public class DevSimulateDTO {

    @Schema(description = "动作：CHANGE-模拟活动变更（改期/改标题/改售卖时间），CANCEL-模拟活动取消，PUBLISH-模拟活动发布并发布 catalog.event.published", example = "CHANGE")
    @NotBlank(message = "action 不能为空")
    private String action;

    @Schema(description = "新的开始时间（UTC，ISO-8601）；CHANGE 时可选，不传则默认顺延 1 天")
    private LocalDateTime startTime;

    @Schema(description = "新的结束时间（UTC，ISO-8601）；CHANGE 时可选，不传则按原时长顺延")
    private LocalDateTime endTime;

    @Schema(description = "新的开售时间（UTC，ISO-8601）；CHANGE 时可选")
    private LocalDateTime saleStartTime;

    @Schema(description = "新的停售时间（UTC，ISO-8601）；CHANGE 时可选")
    private LocalDateTime saleEndTime;

    @Schema(description = "新的标题；CHANGE 时可选")
    private String title;

    @Schema(description = "取消原因；CANCEL 时可选，默认“主办方取消活动”")
    private String cancelReason;
}
