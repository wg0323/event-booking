package com.eventbooking.catalog.organizer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 主办方主页视图。
 */
@Data
@Schema(description = "主办方主页视图")
public class OrganizerVO {

    @Schema(description = "主办方 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "主办方名称")
    private String name;

    @Schema(description = "主办方简介")
    private String bio;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;

    @Schema(description = "主办方状态：PENDING/ACTIVE/SUSPENDED")
    private String organizerStatus;

    @Schema(description = "已发布未结束活动数量")
    private Integer eventCount;
}
