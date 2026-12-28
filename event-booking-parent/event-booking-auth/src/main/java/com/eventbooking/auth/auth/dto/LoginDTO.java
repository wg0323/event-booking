package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 登录请求。
 */
@Data
@Schema(description = "登录请求")
public class LoginDTO {

    @Schema(description = "登录邮箱", example = "linxiao@example.com")
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;

    @Schema(description = "登录密码", example = "UserPass123")
    @NotBlank(message = "密码不能为空")
    private String password;

    @Schema(description = "设备标识（可选）", example = "android-emulator-1")
    @Size(max = 128, message = "设备标识过长")
    private String deviceId;

    @Schema(description = "设备名称（可选）", example = "Pixel 10 Pro XL")
    @Size(max = 128, message = "设备名称过长")
    private String deviceName;
}
