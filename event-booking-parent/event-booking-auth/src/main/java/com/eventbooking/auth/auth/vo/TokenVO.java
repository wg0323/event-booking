package com.eventbooking.auth.auth.vo;

import com.eventbooking.auth.account.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录令牌视图。
 */
@Data
@Schema(description = "登录令牌视图")
public class TokenVO {

    @Schema(description = "access token（JWT，默认 15 分钟有效）")
    private String accessToken;

    @Schema(description = "refresh token（JWT，默认 30 天有效，刷新时轮换）")
    private String refreshToken;

    @Schema(description = "令牌类型，固定为 Bearer", example = "Bearer")
    private String tokenType;

    @Schema(description = "access token 有效秒数", example = "900")
    private Long expiresInSeconds;

    @Schema(description = "当前用户资料")
    private UserProfileVO user;
}
