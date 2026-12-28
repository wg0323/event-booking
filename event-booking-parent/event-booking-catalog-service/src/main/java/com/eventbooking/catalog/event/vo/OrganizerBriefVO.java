package com.eventbooking.catalog.event.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 主办方简要视图（活动详情内嵌）。
 */
@Data
@Schema(description = "主办方简要视图")
public class OrganizerBriefVO {

    @Schema(description = "主办方 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "主办方名称")
    private String name;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;

    @Schema(description = "主办方简介")
    private String bio;
}
