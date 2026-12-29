package com.eventbooking.catalog.organizer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 当前登录用户的主办方账号 VO（含收款账户）。
 */
@Data
@Schema(description = "我的主办方账号")
public class OrganizerAccountVO {

    @Schema(description = "主办方 ID", type = "string")
    private Long id;

    @Schema(description = "所属用户 ID", type = "string")
    private Long userId;

    @Schema(description = "主办方名称")
    private String name;

    @Schema(description = "主办方简介")
    private String bio;

    @Schema(description = "头像对象 key")
    private String avatarObjectKey;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;

    @Schema(description = "联系邮箱")
    private String contactEmail;

    @Schema(description = "主办方状态：PENDING/ACTIVE/SUSPENDED")
    private String organizerStatus;

    @Schema(description = "收款账户列表")
    private List<PayoutAccountVO> payoutAccounts;
}
