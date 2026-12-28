package com.eventbooking.auth.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 更新个人资料请求。
 */
@Data
@Schema(description = "更新个人资料请求")
public class UserUpdateDTO {

    @Schema(description = "昵称（1~64 字符）", example = "林晓")
    @Size(max = 64, message = "昵称最多 64 个字符")
    private String displayName;

    @Schema(description = "头像对象 key，必须以 avatar/ 开头", example = "avatar/avatar-user.jpg")
    @Size(max = 255, message = "头像对象 key 过长")
    private String avatarObjectKey;

    @Schema(description = "生日（yyyy-MM-dd），不能晚于今天", example = "1996-04-12")
    @Past(message = "生日必须早于今天")
    private LocalDate birthDate;

    @Schema(description = "城市编码（15 个种子城市之一）", example = "310000")
    private String cityCode;

    @Schema(description = "国家/地区编码", example = "CN")
    private String countryCode;

    @Schema(description = "个人简介（最多 500 字符）", example = "喜欢城市音乐现场与独立设计。")
    @Size(max = 500, message = "个人简介最多 500 个字符")
    private String bio;

    @Schema(description = "是否完成引导（true 表示完成/跳过引导）", example = "true")
    private Boolean onboardingCompleted;
}
