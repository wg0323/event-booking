package com.eventbooking.api.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户简要信息（跨服务只读视图）。
 */
@Data
@Schema(description = "用户简要信息")
public class UserBriefDTO {

    @Schema(description = "用户 ID", type = "string")
    private Long id;

    @Schema(description = "昵称")
    private String displayName;

    @Schema(description = "头像对象 key")
    private String avatarObjectKey;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;
}
