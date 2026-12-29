package com.eventbooking.catalog.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 主办方取消活动请求。
 */
@Data
@Schema(description = "主办方取消活动请求")
public class OrganizerEventCancelDTO {

    @Schema(description = "取消原因")
    @Size(max = 255, message = "取消原因不能超过 255 个字符")
    private String reason;
}
