package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求。
 */
@Data
@Schema(description = "注册请求")
public class RegisterDTO {

    @Schema(description = "昵称（1~64 字符）", example = "林晓")
    @NotBlank(message = "昵称不能为空")
    @Size(max = 64, message = "昵称最多 64 个字符")
    private String displayName;

    @Schema(description = "登录邮箱", example = "linxiao@example.com")
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;

    @Schema(description = "密码（至少 8 位且同时包含字母和数字）", example = "UserPass123")
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度需为 8~64 位")
    private String password;

    @Schema(description = "确认密码，必须与密码一致", example = "UserPass123")
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;
}
