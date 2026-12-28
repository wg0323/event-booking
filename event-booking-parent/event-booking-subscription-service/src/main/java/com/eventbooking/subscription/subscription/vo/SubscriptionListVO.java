package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订阅列表视图。
 */
@Data
@Schema(description = "订阅列表视图")
public class SubscriptionListVO {

    @Schema(description = "生效中的订阅列表")
    private List<SubscriptionVO> items;
}
