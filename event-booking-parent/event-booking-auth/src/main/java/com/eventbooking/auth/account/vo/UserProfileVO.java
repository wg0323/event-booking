package com.eventbooking.auth.account.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 用户资料视图。
 */
@Data
@Schema(description = "用户资料视图")
public class UserProfileVO {

    @Schema(description = "用户 ID（字符串形式，防 JS 精度丢失）", type = "string")
    private Long id;

    @Schema(description = "登录邮箱")
    private String email;

    @Schema(description = "昵称")
    private String displayName;

    @Schema(description = "头像预签名 URL")
    private String avatarUrl;

    @Schema(description = "头像对象 key（avatar/ 前缀）")
    private String avatarObjectKey;

    @Schema(description = "生日（yyyy-MM-dd）")
    private LocalDate birthDate;

    @Schema(description = "城市编码")
    private String cityCode;

    @Schema(description = "城市名称")
    private String cityName;

    @Schema(description = "国家/地区编码")
    private String countryCode;

    @Schema(description = "个人简介")
    private String bio;

    @Schema(description = "兴趣分类编码列表")
    private List<String> interests;

    @Schema(description = "是否已完成引导")
    private Boolean onboardingCompleted;

    @Schema(description = "邮箱是否已验证")
    private Boolean emailVerified;
}
