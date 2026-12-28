package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 邮箱验证码校验请求。
 */
@Data
@Schema(description = "邮箱验证码校验请求")
public class VerifyEmailDTO {

    @Schema(description = "邮箱", example = "linxiao@example.com")
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱过长")
    private String email;

    @Schema(description = "6 位数字验证码", example = "123456")
    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "\\d{6}", message = "验证码需为 6 位数字")
    private String code;
}
