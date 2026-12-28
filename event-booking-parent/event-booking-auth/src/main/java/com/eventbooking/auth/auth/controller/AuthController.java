package com.eventbooking.auth.auth.controller;

import com.eventbooking.auth.auth.dto.LoginDTO;
import com.eventbooking.auth.auth.dto.PasswordResetConfirmDTO;
import com.eventbooking.auth.auth.dto.PasswordResetRequestDTO;
import com.eventbooking.auth.auth.dto.RefreshTokenDTO;
import com.eventbooking.auth.auth.dto.RegisterDTO;
import com.eventbooking.auth.auth.dto.SendCodeDTO;
import com.eventbooking.auth.auth.dto.VerifyEmailDTO;
import com.eventbooking.auth.auth.service.AuthService;
import com.eventbooking.auth.auth.vo.RegisterVO;
import com.eventbooking.auth.auth.vo.TokenVO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册、邮箱验证码、登录、刷新、登出、密码重置。
 */
@Tag(name = "账号认证", description = "邮箱注册登录、验证码校验、令牌刷新/登出与密码重置（认证接口不做幂等缓存）")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册账号", description = "创建未验证账号并发送 6 位邮箱验证码（10 分钟有效、60 秒重发间隔）；未验证邮箱可重复注册以重发验证码")
    @ApiResponse(responseCode = "200", description = "注册成功，验证码已发送")
    @ApiResponse(responseCode = "409", description = "邮箱已注册并已验证")
    @ApiResponse(responseCode = "429", description = "验证码发送过于频繁")
    @PostMapping("/register")
    public Result<RegisterVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    @Operation(summary = "重发注册验证码", description = "对存在且未验证的邮箱重发注册验证码；未知邮箱同样返回成功以避免账号探测")
    @ApiResponse(responseCode = "200", description = "请求已受理")
    @ApiResponse(responseCode = "429", description = "验证码发送过于频繁")
    @PostMapping("/email-verifications")
    public Result<Void> sendRegisterCode(@Valid @RequestBody SendCodeDTO dto) {
        authService.sendRegisterCode(dto);
        return Result.ok();
    }

    @Operation(summary = "校验注册验证码并自动登录", description = "校验 6 位注册验证码；成功后标记邮箱已验证并签发 access/refresh token")
    @ApiResponse(responseCode = "200", description = "验证成功并返回登录令牌")
    @ApiResponse(responseCode = "400", description = "验证码错误或已过期")
    @PostMapping("/email-verifications/verify")
    public Result<TokenVO> verifyEmail(@Valid @RequestBody VerifyEmailDTO dto) {
        return Result.ok(authService.verifyEmail(dto));
    }

    @Operation(summary = "邮箱密码登录", description = "校验邮箱与密码并签发令牌；失败按账号与 IP 限频，错误信息不区分账号是否存在")
    @ApiResponse(responseCode = "200", description = "登录成功，返回令牌与用户资料")
    @ApiResponse(responseCode = "401", description = "邮箱或密码错误")
    @ApiResponse(responseCode = "403", description = "邮箱未验证或账号被禁用")
    @ApiResponse(responseCode = "429", description = "登录失败次数过多")
    @PostMapping("/login")
    public Result<TokenVO> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String clientIp = forwardedFor != null && !forwardedFor.isBlank()
                ? forwardedFor.split(",")[0].trim() : request.getRemoteAddr();
        return Result.ok(authService.login(dto, clientIp));
    }

    @Operation(summary = "刷新令牌", description = "使用 refresh token 换取新的 access/refresh token；refresh token 轮换后旧值立即失效")
    @ApiResponse(responseCode = "200", description = "刷新成功，返回新令牌")
    @ApiResponse(responseCode = "401", description = "refresh token 无效、已撤销或已被轮换")
    @PostMapping("/refresh")
    public Result<TokenVO> refresh(@Valid @RequestBody RefreshTokenDTO dto) {
        return Result.ok(authService.refresh(dto));
    }

    @Operation(summary = "退出当前设备登录", description = "撤销当前会话，旧 access token 下一次请求立即返回 401")
    @ApiResponse(responseCode = "200", description = "退出成功")
    @ApiResponse(responseCode = "401", description = "未登录或会话已失效")
    @PostMapping("/logout")
    public Result<Void> logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        authService.logout(loginUser.getUserId(), loginUser.getSid());
        return Result.ok();
    }

    @Operation(summary = "请求重置密码验证码", description = "向账号邮箱发送重置验证码；无论邮箱是否存在均返回成功，60 秒内不重复发送")
    @ApiResponse(responseCode = "200", description = "请求已受理")
    @PostMapping("/password-reset/request")
    public Result<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequestDTO dto) {
        authService.passwordResetRequest(dto);
        return Result.ok();
    }

    @Operation(summary = "确认重置密码", description = "校验重置验证码后先撤销该用户全部在线会话，再更新密码；旧令牌随即失效")
    @ApiResponse(responseCode = "200", description = "密码重置成功")
    @ApiResponse(responseCode = "400", description = "验证码错误/过期或新密码不合规")
    @PostMapping("/password-reset/confirm")
    public Result<Void> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmDTO dto) {
        authService.passwordResetConfirm(dto);
        return Result.ok();
    }
}
