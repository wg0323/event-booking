package com.eventbooking.auth.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.eventbooking.api.notification.EmailSendDTO;
import com.eventbooking.api.notification.NotificationClient;
import com.eventbooking.auth.account.entity.UserAccount;
import com.eventbooking.auth.account.entity.UserSession;
import com.eventbooking.auth.account.mapper.UserSessionMapper;
import com.eventbooking.auth.account.service.UserService;
import com.eventbooking.auth.auth.dto.LoginDTO;
import com.eventbooking.auth.auth.dto.PasswordResetConfirmDTO;
import com.eventbooking.auth.auth.dto.PasswordResetRequestDTO;
import com.eventbooking.auth.auth.dto.RefreshTokenDTO;
import com.eventbooking.auth.auth.dto.RegisterDTO;
import com.eventbooking.auth.auth.dto.SendCodeDTO;
import com.eventbooking.auth.auth.dto.VerifyEmailDTO;
import com.eventbooking.auth.auth.entity.VerificationCode;
import com.eventbooking.auth.auth.mapper.VerificationCodeMapper;
import com.eventbooking.auth.auth.service.AuthService;
import com.eventbooking.auth.auth.vo.RegisterVO;
import com.eventbooking.auth.auth.vo.TokenVO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.jwt.JwtClaims;
import com.eventbooking.common.jwt.JwtUtils;
import com.eventbooking.common.result.Result;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.security.SecurityProperties;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RScript;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 认证服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String SCENE_REGISTER = "REGISTER";
    private static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";
    private static final int CODE_TTL_MINUTES = 10;
    private static final int CODE_RESEND_SECONDS = 60;
    private static final int CODE_MAX_ATTEMPTS = 5;
    private static final int LOGIN_FAIL_LIMIT = 10;
    private static final int LOGIN_FAIL_WINDOW_MINUTES = 15;
    private static final String SESSION_KEY_PREFIX = "auth:session:";
    private static final String USER_SESSIONS_KEY_PREFIX = "auth:user_sessions:";
    private static final String LOGIN_FAIL_KEY_PREFIX = "auth:login_fail:";
    private static final String LOGIN_FAIL_IP_KEY_PREFIX = "auth:login_fail_ip:";
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,64}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final String REVOKE_LUA =
            "local sids = redis.call('SMEMBERS', KEYS[1]) "
                    + "for i = 1, #sids do redis.call('DEL', 'auth:session:' .. sids[i]) end "
                    + "redis.call('DEL', KEYS[1]) "
                    + "return #sids";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserService userService;
    private final VerificationCodeMapper verificationCodeMapper;
    private final UserSessionMapper userSessionMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationClient notificationClient;
    private final SecurityProperties securityProperties;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedissonClient redissonClient;
    private final IdentifierGenerator identifierGenerator;
    private final TransactionTemplate transactionTemplate;

    @Override
    public RegisterVO register(RegisterDTO dto) {
        validatePassword(dto.getPassword(), "密码");
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "两次输入的密码不一致");
        }
        String email = normalizeEmail(dto.getEmail());
        String[] rawCodeHolder = new String[1];
        transactionTemplate.execute(status -> {
            UserAccount existing = findAccountByEmail(email);
            if (existing != null && existing.getEmailVerifiedTime() != null) {
                throw new BizException(ErrorCode.AUTH_EMAIL_ALREADY_REGISTERED);
            }
            checkCodeCooldown(email, SCENE_REGISTER);
            LocalDateTime now = TimeUtils.nowUtc();
            if (existing == null) {
                UserAccount account = new UserAccount();
                account.setEmail(email);
                account.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
                account.setDisplayName(dto.getDisplayName().trim());
                account.setAccountStatus("ACTIVE");
                account.setOnboardingCompleted(false);
                account.setCreateTime(now);
                account.setUpdateTime(now);
                userService.save(account);
            } else {
                existing.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
                existing.setDisplayName(dto.getDisplayName().trim());
                existing.setAccountStatus("ACTIVE");
                existing.setUpdateTime(now);
                userService.updateById(existing);
            }
            rawCodeHolder[0] = createVerificationCode(email, SCENE_REGISTER);
            return null;
        });
        sendVerificationEmail(email, SCENE_REGISTER, rawCodeHolder[0]);
        return buildRegisterVO(email);
    }

    @Override
    public void sendRegisterCode(SendCodeDTO dto) {
        String email = normalizeEmail(dto.getEmail());
        String[] rawCodeHolder = new String[1];
        Boolean shouldSend = transactionTemplate.execute(status -> {
            UserAccount account = findAccountByEmail(email);
            if (account == null || account.getEmailVerifiedTime() != null) {
                return false;
            }
            checkCodeCooldown(email, SCENE_REGISTER);
            rawCodeHolder[0] = createVerificationCode(email, SCENE_REGISTER);
            return true;
        });
        if (Boolean.TRUE.equals(shouldSend)) {
            sendVerificationEmail(email, SCENE_REGISTER, rawCodeHolder[0]);
        }
    }

    @Override
    public TokenVO verifyEmail(VerifyEmailDTO dto) {
        String email = normalizeEmail(dto.getEmail());
        UserAccount account = findAccountByEmail(email);
        if (account == null) {
            throw new BizException(ErrorCode.AUTH_CODE_INVALID);
        }
        VerificationCode code = validateVerificationCode(email, SCENE_REGISTER, dto.getCode());
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = TimeUtils.nowUtc();
            code.setUsedTime(now);
            code.setUpdateTime(now);
            verificationCodeMapper.updateById(code);
            if (account.getEmailVerifiedTime() == null) {
                account.setEmailVerifiedTime(now);
                account.setUpdateTime(now);
                userService.updateById(account);
            }
        });
        if (account.getEmailVerifiedTime() == null) {
            account.setEmailVerifiedTime(TimeUtils.nowUtc());
        }
        return issueNewSession(account, null, "web-verify");
    }

    @Override
    public TokenVO login(LoginDTO dto, String clientIp) {
        String email = normalizeEmail(dto.getEmail());
        String ip = StringUtils.hasText(clientIp) ? clientIp : "unknown";
        checkLoginRateLimit(email, ip);
        UserAccount account = findAccountByEmail(email);
        if (account == null || !passwordEncoder.matches(dto.getPassword(), account.getPasswordHash())) {
            recordLoginFailure(email, ip);
            throw new BizException(ErrorCode.AUTH_INVALID_CREDENTIALS);
        }
        if (!"ACTIVE".equals(account.getAccountStatus())) {
            throw new BizException(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }
        if (account.getEmailVerifiedTime() == null) {
            throw new BizException(ErrorCode.AUTH_EMAIL_NOT_VERIFIED);
        }
        clearLoginFailure(email, ip);
        account.setLastLoginTime(TimeUtils.nowUtc());
        account.setUpdateTime(TimeUtils.nowUtc());
        userService.updateById(account);
        return issueNewSession(account, dto.getDeviceId(), dto.getDeviceName());
    }

    @Override
    public TokenVO refresh(RefreshTokenDTO dto) {
        JwtClaims claims;
        try {
            claims = JwtUtils.parseToken(securityProperties.getJwt().getSecret(), dto.getRefreshToken());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        if (!JwtUtils.TOKEN_TYPE_REFRESH.equals(claims.getTokenType()) || claims.getSid() == null
                || claims.getUserId() == null) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        Long sessionId;
        try {
            sessionId = Long.valueOf(claims.getSid());
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        UserSession session = userSessionMapper.selectById(sessionId);
        LocalDateTime now = TimeUtils.nowUtc();
        if (session == null || session.getRevokedTime() != null || session.getExpiresTime().isBefore(now)
                || !session.getUserId().equals(claims.getUserId())) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        if (!session.getRefreshTokenHash().equals(sha256Hex(dto.getRefreshToken()))) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        Boolean sessionExists = stringRedisTemplate.hasKey(SESSION_KEY_PREFIX + claims.getSid());
        if (!Boolean.TRUE.equals(sessionExists)) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        UserAccount account = userService.getById(claims.getUserId());
        if (account == null || !"ACTIVE".equals(account.getAccountStatus())
                || account.getEmailVerifiedTime() == null) {
            throw new BizException(ErrorCode.AUTH_INVALID_TOKEN);
        }
        long refreshTtlDays = securityProperties.getJwt().getRefreshTtlDays();
        String newRefreshToken = JwtUtils.createRefreshToken(securityProperties.getJwt().getSecret(),
                account.getId(), claims.getSid(), Duration.ofDays(refreshTtlDays));
        LocalDateTime newExpires = now.plusDays(refreshTtlDays);
        session.setRefreshTokenHash(sha256Hex(newRefreshToken));
        session.setExpiresTime(newExpires);
        session.setLastActiveTime(now);
        session.setUpdateTime(now);
        userSessionMapper.updateById(session);
        long expiresAtMillis = System.currentTimeMillis() + Duration.ofDays(refreshTtlDays).toMillis();
        Map<String, String> sessionFields = new HashMap<>();
        sessionFields.put("userId", String.valueOf(account.getId()));
        sessionFields.put("expiresAt", String.valueOf(expiresAtMillis));
        stringRedisTemplate.opsForHash().putAll(SESSION_KEY_PREFIX + claims.getSid(), sessionFields);
        stringRedisTemplate.expire(SESSION_KEY_PREFIX + claims.getSid(), Duration.ofDays(refreshTtlDays));
        String accessToken = JwtUtils.createAccessToken(securityProperties.getJwt().getSecret(),
                account.getId(), claims.getSid(),
                Duration.ofMinutes(securityProperties.getJwt().getAccessTtlMinutes()));
        return buildTokenVO(accessToken, newRefreshToken, account.getId());
    }

    @Override
    public void logout(Long userId, String sid) {
        if (sid == null || sid.isEmpty()) {
            return;
        }
        stringRedisTemplate.delete(SESSION_KEY_PREFIX + sid);
        stringRedisTemplate.opsForSet().remove(USER_SESSIONS_KEY_PREFIX + userId, sid);
        try {
            long sessionId = Long.parseLong(sid);
            LocalDateTime now = TimeUtils.nowUtc();
            userSessionMapper.update(null, new LambdaUpdateWrapper<UserSession>()
                    .eq(UserSession::getId, sessionId)
                    .eq(UserSession::getUserId, userId)
                    .isNull(UserSession::getRevokedTime)
                    .set(UserSession::getRevokedTime, now)
                    .set(UserSession::getUpdateTime, now));
        } catch (NumberFormatException e) {
            log.warn("登出时会话 ID 非法 sid={}", sid);
        }
    }

    @Override
    public void passwordResetRequest(PasswordResetRequestDTO dto) {
        String email = normalizeEmail(dto.getEmail());
        String[] rawCodeHolder = new String[1];
        Boolean created = transactionTemplate.execute(status -> {
            UserAccount account = findAccountByEmail(email);
            if (account == null || !"ACTIVE".equals(account.getAccountStatus())) {
                return false;
            }
            if (isCodeInCooldown(email, SCENE_RESET_PASSWORD)) {
                return false;
            }
            rawCodeHolder[0] = createVerificationCode(email, SCENE_RESET_PASSWORD);
            return true;
        });
        if (Boolean.TRUE.equals(created)) {
            try {
                sendVerificationEmail(email, SCENE_RESET_PASSWORD, rawCodeHolder[0]);
            } catch (BizException e) {
                log.warn("重置密码验证码邮件发送失败，用户可稍后重试 email={}", maskEmail(email));
            }
        }
    }

    @Override
    public void passwordResetConfirm(PasswordResetConfirmDTO dto) {
        validatePassword(dto.getNewPassword(), "新密码");
        String email = normalizeEmail(dto.getEmail());
        UserAccount account = findAccountByEmail(email);
        if (account == null || !"ACTIVE".equals(account.getAccountStatus())) {
            throw new BizException(ErrorCode.AUTH_CODE_INVALID);
        }
        VerificationCode code = validateVerificationCode(email, SCENE_RESET_PASSWORD, dto.getCode());
        try {
            redissonClient.getScript(StringCodec.INSTANCE).eval(RScript.Mode.READ_WRITE, REVOKE_LUA,
                    RScript.ReturnType.INTEGER,
                    Collections.singletonList(USER_SESSIONS_KEY_PREFIX + account.getId()));
        } catch (Exception e) {
            log.error("重置密码撤销在线会话失败 userId={}", account.getId(), e);
            throw new BizException(ErrorCode.AUTH_SESSION_UNAVAILABLE);
        }
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = TimeUtils.nowUtc();
            UserAccount update = new UserAccount();
            update.setId(account.getId());
            update.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
            update.setUpdateTime(now);
            userService.updateById(update);
            code.setUsedTime(now);
            code.setUpdateTime(now);
            verificationCodeMapper.updateById(code);
            userSessionMapper.update(null, new LambdaUpdateWrapper<UserSession>()
                    .eq(UserSession::getUserId, account.getId())
                    .isNull(UserSession::getRevokedTime)
                    .set(UserSession::getRevokedTime, now)
                    .set(UserSession::getUpdateTime, now));
        });
    }

    private TokenVO issueNewSession(UserAccount account, String deviceId, String deviceName) {
        long sessionId = identifierGenerator.nextId(new UserSession()).longValue();
        String sid = String.valueOf(sessionId);
        long refreshTtlDays = securityProperties.getJwt().getRefreshTtlDays();
        LocalDateTime now = TimeUtils.nowUtc();
        LocalDateTime expiresTime = now.plusDays(refreshTtlDays);
        String accessToken = JwtUtils.createAccessToken(securityProperties.getJwt().getSecret(),
                account.getId(), sid, Duration.ofMinutes(securityProperties.getJwt().getAccessTtlMinutes()));
        String refreshToken = JwtUtils.createRefreshToken(securityProperties.getJwt().getSecret(),
                account.getId(), sid, Duration.ofDays(refreshTtlDays));
        UserSession session = new UserSession();
        session.setId(sessionId);
        session.setUserId(account.getId());
        session.setRefreshTokenHash(sha256Hex(refreshToken));
        session.setDeviceId(deviceId);
        session.setDeviceName(deviceName);
        session.setExpiresTime(expiresTime);
        session.setLastActiveTime(now);
        session.setCreateTime(now);
        session.setUpdateTime(now);
        userSessionMapper.insert(session);

        long expiresAtMillis = System.currentTimeMillis() + Duration.ofDays(refreshTtlDays).toMillis();
        Map<String, String> sessionFields = new HashMap<>();
        sessionFields.put("userId", String.valueOf(account.getId()));
        sessionFields.put("expiresAt", String.valueOf(expiresAtMillis));
        stringRedisTemplate.opsForHash().putAll(SESSION_KEY_PREFIX + sid, sessionFields);
        stringRedisTemplate.expire(SESSION_KEY_PREFIX + sid, Duration.ofDays(refreshTtlDays));
        stringRedisTemplate.opsForSet().add(USER_SESSIONS_KEY_PREFIX + account.getId(), sid);
        stringRedisTemplate.expire(USER_SESSIONS_KEY_PREFIX + account.getId(),
                Duration.ofDays(refreshTtlDays + 1));
        return buildTokenVO(accessToken, refreshToken, account.getId());
    }

    private TokenVO buildTokenVO(String accessToken, String refreshToken, Long userId) {
        TokenVO vo = new TokenVO();
        vo.setAccessToken(accessToken);
        vo.setRefreshToken(refreshToken);
        vo.setTokenType("Bearer");
        vo.setExpiresInSeconds(securityProperties.getJwt().getAccessTtlMinutes() * 60);
        vo.setUser(userService.getProfile(userId));
        return vo;
    }

    private RegisterVO buildRegisterVO(String email) {
        RegisterVO vo = new RegisterVO();
        vo.setEmail(email);
        vo.setExpiresInSeconds(CODE_TTL_MINUTES * 60);
        vo.setResendAfterSeconds(CODE_RESEND_SECONDS);
        return vo;
    }

    private String createVerificationCode(String email, String scene) {
        String rawCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        LocalDateTime now = TimeUtils.nowUtc();
        VerificationCode entity = new VerificationCode();
        entity.setTarget(email);
        entity.setScene(scene);
        entity.setCodeHash(hmacSha256Hex(scene + ":" + email + ":" + rawCode));
        entity.setExpiresTime(now.plusMinutes(CODE_TTL_MINUTES));
        entity.setAttemptCount(0);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        verificationCodeMapper.insert(entity);
        return rawCode;
    }

    private VerificationCode latestCode(String email, String scene) {
        return verificationCodeMapper.selectOne(new LambdaQueryWrapper<VerificationCode>()
                .eq(VerificationCode::getTarget, email)
                .eq(VerificationCode::getScene, scene)
                .orderByDesc(VerificationCode::getCreateTime)
                .orderByDesc(VerificationCode::getId)
                .last("LIMIT 1"));
    }

    private boolean isCodeInCooldown(String email, String scene) {
        VerificationCode latest = latestCode(email, scene);
        return latest != null && latest.getCreateTime() != null
                && latest.getCreateTime().isAfter(TimeUtils.nowUtc().minusSeconds(CODE_RESEND_SECONDS));
    }

    private void checkCodeCooldown(String email, String scene) {
        if (isCodeInCooldown(email, scene)) {
            throw new BizException(ErrorCode.AUTH_CODE_FREQUENT);
        }
    }

    private VerificationCode validateVerificationCode(String email, String scene, String rawCode) {
        VerificationCode latest = latestCode(email, scene);
        LocalDateTime now = TimeUtils.nowUtc();
        if (latest == null || latest.getUsedTime() != null) {
            throw new BizException(ErrorCode.AUTH_CODE_INVALID);
        }
        if (latest.getExpiresTime() != null && now.isAfter(latest.getExpiresTime())) {
            throw new BizException(ErrorCode.AUTH_CODE_EXPIRED);
        }
        int attempts = latest.getAttemptCount() == null ? 0 : latest.getAttemptCount();
        if (attempts >= CODE_MAX_ATTEMPTS) {
            throw new BizException(ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
        }
        String expected = hmacSha256Hex(scene + ":" + email + ":" + rawCode);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                latest.getCodeHash().getBytes(StandardCharsets.UTF_8))) {
            int nextAttempts = attempts + 1;
            latest.setAttemptCount(nextAttempts);
            latest.setUpdateTime(now);
            verificationCodeMapper.updateById(latest);
            if (nextAttempts >= CODE_MAX_ATTEMPTS) {
                throw new BizException(ErrorCode.AUTH_CODE_ATTEMPTS_EXCEEDED);
            }
            throw new BizException(ErrorCode.AUTH_CODE_INVALID);
        }
        return latest;
    }

    private void sendVerificationEmail(String email, String scene, String rawCode) {
        EmailSendDTO dto = new EmailSendDTO();
        dto.setRequestId(UUID.randomUUID().toString());
        dto.setTo(email);
        if (SCENE_REGISTER.equals(scene)) {
            dto.setTemplateCode(EventMessageConstant.EMAIL_TEMPLATE_VERIFY);
        } else {
            dto.setTemplateCode(EventMessageConstant.EMAIL_TEMPLATE_RESET_PASSWORD);
        }
        Map<String, String> variables = new HashMap<>();
        variables.put("code", rawCode);
        variables.put("expireMinutes", String.valueOf(CODE_TTL_MINUTES));
        variables.put("email", maskEmail(email));
        dto.setVariables(variables);
        Result<Void> result;
        try {
            result = notificationClient.sendEmail(dto);
        } catch (Exception e) {
            log.warn("调用通知服务发送验证码邮件失败 email={}", maskEmail(email), e);
            throw new BizException(ErrorCode.EMAIL_SEND_FAILED);
        }
        if (result == null || !"OK".equals(result.getCode())) {
            log.warn("通知服务返回邮件发送失败 email={} code={}", maskEmail(email),
                    result == null ? null : result.getCode());
            throw new BizException(ErrorCode.EMAIL_SEND_FAILED);
        }
    }

    private UserAccount findAccountByEmail(String email) {
        return userService.getOne(new LambdaQueryWrapper<UserAccount>()
                .eq(UserAccount::getEmail, email)
                .last("LIMIT 1"));
    }

    private void checkLoginRateLimit(String email, String ip) {
        if (currentFailCount(LOGIN_FAIL_KEY_PREFIX + email) >= LOGIN_FAIL_LIMIT
                || currentFailCount(LOGIN_FAIL_IP_KEY_PREFIX + ip) >= LOGIN_FAIL_LIMIT) {
            throw new BizException(ErrorCode.AUTH_RATE_LIMITED);
        }
    }

    private int currentFailCount(String key) {
        String value = stringRedisTemplate.opsForValue().get(key);
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void recordLoginFailure(String email, String ip) {
        incrementWithWindow(LOGIN_FAIL_KEY_PREFIX + email);
        incrementWithWindow(LOGIN_FAIL_IP_KEY_PREFIX + ip);
    }

    private void incrementWithWindow(String key) {
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            stringRedisTemplate.expire(key, Duration.ofMinutes(LOGIN_FAIL_WINDOW_MINUTES));
        }
    }

    private void clearLoginFailure(String email, String ip) {
        stringRedisTemplate.delete(LOGIN_FAIL_KEY_PREFIX + email);
        stringRedisTemplate.delete(LOGIN_FAIL_IP_KEY_PREFIX + ip);
    }

    private void validatePassword(String password, String label) {
        if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, label + "需至少 8 位且同时包含字母和数字");
        }
    }

    private String normalizeEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches() || normalized.length() > 128) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "邮箱格式不正确");
        }
        return normalized;
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? email.substring(at) : "");
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    private String hmacSha256Hex(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(securityProperties.getJwt().getSecret()
                    .getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return toHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("计算验证码哈希失败", e);
        }
    }

    private String sha256Hex(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM 不支持 SHA-256", e);
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(Character.forDigit((value >> 4) & 0xF, 16))
                    .append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString();
    }
}
