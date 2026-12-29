package com.eventbooking.catalog.organizer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 申请成为主办方请求。
 */
@Data
@Schema(description = "主办方申请请求")
public class OrganizerApplyDTO {

    @Schema(description = "主办方名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "主办方名称不能为空")
    @Size(max = 128, message = "主办方名称不能超过 128 个字符")
    private String name;

    @Schema(description = "主办方简介")
    @Size(max = 1000, message = "简介不能超过 1000 个字符")
    private String bio;

    @Schema(description = "头像对象 key（avatar/ 前缀）")
    @Size(max = 255, message = "头像对象 key 过长")
    private String avatarObjectKey;

    @Schema(description = "联系邮箱")
    @Email(message = "联系邮箱格式不合法")
    @Size(max = 128, message = "联系邮箱过长")
    private String contactEmail;
}
