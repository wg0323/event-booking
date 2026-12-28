package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 重置密码确认请求。
 */
@Data
@Schema(description = "重置密码确认请求")
public class PasswordResetConfirmDTO {

    @Schema(description = "账号邮箱", example = "linxiao@example.com")
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;

    @Schema(description = "6 位数字重置验证码", example = "654321")
    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "\\d{6}", message = "验证码需为 6 位数字")
    private String code;

    @Schema(description = "新密码（至少 8 位且同时包含字母和数字）", example = "NewPassw0rd456")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度需为 8~64 位")
    private String newPassword;
}
