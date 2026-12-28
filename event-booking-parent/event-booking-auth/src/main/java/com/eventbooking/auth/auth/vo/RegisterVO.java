package com.eventbooking.auth.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 注册结果视图。
 */
@Data
@Schema(description = "注册结果视图")
public class RegisterVO {

    @Schema(description = "已发送验证码的邮箱")
    private String email;

    @Schema(description = "验证码有效期（秒）", example = "600")
    private Integer expiresInSeconds;

    @Schema(description = "可重发验证码的间隔（秒）", example = "60")
    private Integer resendAfterSeconds;
}
