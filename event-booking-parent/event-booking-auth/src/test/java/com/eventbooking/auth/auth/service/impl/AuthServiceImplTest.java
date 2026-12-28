package com.eventbooking.auth.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.eventbooking.api.notification.NotificationClient;
import com.eventbooking.auth.account.entity.UserAccount;
import com.eventbooking.auth.account.mapper.UserSessionMapper;
import com.eventbooking.auth.account.service.UserService;
import com.eventbooking.auth.auth.dto.LoginDTO;
import com.eventbooking.auth.auth.dto.RefreshTokenDTO;
import com.eventbooking.auth.auth.dto.RegisterDTO;
import com.eventbooking.auth.auth.mapper.VerificationCodeMapper;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.framework.security.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserService userService;
    @Mock
    private VerificationCodeMapper verificationCodeMapper;
    @Mock
    private UserSessionMapper userSessionMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private NotificationClient notificationClient;
    @Mock
    private SecurityProperties securityProperties;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private RedissonClient redissonClient;
    @Mock
    private IdentifierGenerator identifierGenerator;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        SecurityProperties.Jwt jwt = new SecurityProperties.Jwt();
        jwt.setSecret("unit-test-secret-key-must-be-at-least-32-bytes-long");
        jwt.setAccessTtlMinutes(15);
        jwt.setRefreshTtlDays(30);
        lenient().when(securityProperties.getJwt()).thenReturn(jwt);
    }

    @Test
    void should_reject_invalid_password_when_register() {
        RegisterDTO dto = registerDto("short", "short");

        BizException exception = assertThrows(BizException.class, () -> authService.register(dto));

        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), exception.getCode());
    }

    @Test
    void should_reject_mismatched_confirm_password_when_register() {
        RegisterDTO dto = registerDto("TestPassw0rd1", "TestPassw0rd2");

        BizException exception = assertThrows(BizException.class, () -> authService.register(dto));

        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), exception.getCode());
        assertEquals("两次输入的密码不一致", exception.getMessage());
    }

    @Test
    void should_reject_invalid_refresh_token() {
        RefreshTokenDTO dto = new RefreshTokenDTO();
        dto.setRefreshToken("not-a-jwt");

        BizException exception = assertThrows(BizException.class, () -> authService.refresh(dto));

        assertEquals(ErrorCode.AUTH_INVALID_TOKEN.getCode(), exception.getCode());
    }

    @Test
    void should_return_invalid_credentials_when_login_password_wrong() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        UserAccount account = new UserAccount();
        account.setId(1L);
        account.setEmail("user@example.com");
        account.setPasswordHash("hash");
        account.setAccountStatus("ACTIVE");
        when(userService.getOne(any(LambdaQueryWrapper.class))).thenReturn(account);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
        LoginDTO dto = new LoginDTO();
        dto.setEmail("user@example.com");
        dto.setPassword("WrongPass1");

        BizException exception = assertThrows(BizException.class, () -> authService.login(dto, "127.0.0.1"));

        assertEquals(ErrorCode.AUTH_INVALID_CREDENTIALS.getCode(), exception.getCode());
    }

    @Test
    void should_reject_login_when_rate_limited() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("10");
        LoginDTO dto = new LoginDTO();
        dto.setEmail("user@example.com");
        dto.setPassword("TestPassw0rd1");

        BizException exception = assertThrows(BizException.class, () -> authService.login(dto, "127.0.0.1"));

        assertEquals(ErrorCode.AUTH_RATE_LIMITED.getCode(), exception.getCode());
    }

    private RegisterDTO registerDto(String password, String confirmPassword) {
        RegisterDTO dto = new RegisterDTO();
        dto.setDisplayName("测试用户");
        dto.setEmail("user@example.com");
        dto.setPassword(password);
        dto.setConfirmPassword(confirmPassword);
        return dto;
    }
}
