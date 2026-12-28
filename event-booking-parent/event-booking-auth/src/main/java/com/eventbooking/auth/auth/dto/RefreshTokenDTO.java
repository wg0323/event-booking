package com.eventbooking.auth.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 刷新令牌请求。
 */
@Data
@Schema(description = "刷新令牌请求")
public class RefreshTokenDTO {

    @Schema(description = "refresh token")
    @NotBlank(message = "refreshToken 不能为空")
    private String refreshToken;
}
