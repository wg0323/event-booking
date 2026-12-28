package com.eventbooking.api.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 主办方简要信息（跨服务只读视图）。
 */
@Data
@Schema(description = "主办方简要信息")
public class OrganizerBriefDTO {

    @Schema(description = "主办方 ID", type = "string")
    private Long id;

    @Schema(description = "主办方名称")
    private String name;

    @Schema(description = "简介")
    private String bio;

    @Schema(description = "头像对象 key")
    private String avatarObjectKey;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;

    @Schema(description = "主办方状态：PENDING/ACTIVE/SUSPENDED")
    private String organizerStatus;
}
