package com.eventbooking.notification.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 全部已读结果视图。
 */
@Data
@Schema(description = "全部已读结果视图")
public class ReadAllVO {

    @Schema(description = "本次标记为已读的通知数量", example = "3")
    private Integer updatedCount;
}
