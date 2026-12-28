package com.eventbooking.subscription.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 提醒扫描结果视图。
 */
@Data
@Schema(description = "提醒扫描结果视图")
public class ReminderScanVO {

    @Schema(description = "本次成功发送的到期提醒数量", example = "1")
    private Integer sentCount;
}
