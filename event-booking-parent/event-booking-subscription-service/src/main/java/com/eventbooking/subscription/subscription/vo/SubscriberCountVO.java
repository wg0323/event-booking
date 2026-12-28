package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 主办方订阅者数量视图。
 */
@Data
@Schema(description = "主办方订阅者数量视图")
public class SubscriberCountVO {

    @Schema(description = "主办方 ID（字符串形式）", type = "string")
    private Long organizerId;

    @Schema(description = "生效中的订阅者数量", example = "12")
    private Integer count;
}
