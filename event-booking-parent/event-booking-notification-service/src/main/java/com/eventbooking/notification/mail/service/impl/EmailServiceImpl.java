package com.eventbooking.notification.mail.service.impl;

import com.eventbooking.api.notification.EmailSendDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.notification.mail.service.EmailService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * 事务邮件发送实现：模板渲染 + requestId 幂等 + MailHog SMTP。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private static final String EMAIL_IDEMPOTENT_PREFIX = "notification:email:req:";

    private final JavaMailSender javaMailSender;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${event-booking.mail.from:no-reply@event-booking.example.com}")
    private String from;

    @Override
    public void sendEmail(EmailSendDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getRequestId()) || !StringUtils.hasText(dto.getTo())
                || !StringUtils.hasText(dto.getTemplateCode())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "邮件请求参数不完整");
        }
        String key = EMAIL_IDEMPOTENT_PREFIX + dto.getRequestId();
        Boolean first;
        try {
            first = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(24));
        } catch (Exception e) {
            log.error("邮件幂等校验访问 Redis 失败 requestId={}", dto.getRequestId(), e);
            throw new BizException(ErrorCode.EMAIL_SEND_FAILED);
        }
        if (!Boolean.TRUE.equals(first)) {
            return;
        }
        RenderedEmail rendered = render(dto.getTemplateCode(), dto.getVariables());
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(dto.getTo());
            helper.setSubject(rendered.subject);
            helper.setText(rendered.body, false);
            javaMailSender.send(mimeMessage);
        } catch (Exception e) {
            try {
                stringRedisTemplate.delete(key);
            } catch (Exception ignored) {
                // 删除失败时幂等键最多保留 24 小时，由用户重发新 requestId 兜底
            }
            log.warn("事务邮件发送失败 requestId={} templateCode={}",
                    dto.getRequestId(), dto.getTemplateCode(), e);
            throw new BizException(ErrorCode.EMAIL_SEND_FAILED);
        }
    }

    private RenderedEmail render(String templateCode, Map<String, String> variables) {
        Map<String, String> vars = variables == null ? Map.of() : variables;
        String code = vars.getOrDefault("code", "");
        String expireMinutes = vars.getOrDefault("expireMinutes", "10");
        if (EventMessageConstant.EMAIL_TEMPLATE_VERIFY.equals(templateCode)) {
            return new RenderedEmail("【Evenro 活动订阅】邮箱验证码",
                    "你好，\n\n你的邮箱验证码是：" + code + "，" + expireMinutes + " 分钟内有效。\n"
                            + "请勿将验证码告知他人；如非本人操作，请忽略本邮件。");
        }
        if (EventMessageConstant.EMAIL_TEMPLATE_RESET_PASSWORD.equals(templateCode)) {
            return new RenderedEmail("【Evenro 活动订阅】重置密码验证码",
                    "你好，\n\n你正在重置密码，验证码为：" + code + "，" + expireMinutes + " 分钟内有效。\n"
                            + "重置成功后所有已登录设备需要重新登录；如非本人操作，请忽略本邮件。");
        }
        throw new BizException(ErrorCode.VALIDATION_ERROR, "不支持的邮件模板: " + templateCode);
    }

    private record RenderedEmail(String subject, String body) {
    }
}
