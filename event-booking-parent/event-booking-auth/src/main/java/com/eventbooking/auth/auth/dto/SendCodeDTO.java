package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送/重发注册邮箱验证码请求。
 */
@Data
@Schema(description = "发送注册邮箱验证码请求")
public class SendCodeDTO {

    @Schema(description = "接收验证码的邮箱", example = "linxiao@example.com")
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;
}
