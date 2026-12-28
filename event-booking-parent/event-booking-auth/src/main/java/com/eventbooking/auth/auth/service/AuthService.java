package com.eventbooking.auth.auth.service;

import com.eventbooking.auth.auth.dto.LoginDTO;
import com.eventbooking.auth.auth.dto.PasswordResetConfirmDTO;
import com.eventbooking.auth.auth.dto.PasswordResetRequestDTO;
import com.eventbooking.auth.auth.dto.RefreshTokenDTO;
import com.eventbooking.auth.auth.dto.RegisterDTO;
import com.eventbooking.auth.auth.dto.SendCodeDTO;
import com.eventbooking.auth.auth.dto.VerifyEmailDTO;
import com.eventbooking.auth.auth.vo.RegisterVO;
import com.eventbooking.auth.auth.vo.TokenVO;

/**
 * 认证服务：注册、验证码、登录、刷新、登出、密码重置。
 */
public interface AuthService {

    RegisterVO register(RegisterDTO dto);

    void sendRegisterCode(SendCodeDTO dto);

    TokenVO verifyEmail(VerifyEmailDTO dto);

    TokenVO login(LoginDTO dto, String clientIp);

    TokenVO refresh(RefreshTokenDTO dto);

    void logout(Long userId, String sid);

    void passwordResetRequest(PasswordResetRequestDTO dto);

    void passwordResetConfirm(PasswordResetConfirmDTO dto);
}
