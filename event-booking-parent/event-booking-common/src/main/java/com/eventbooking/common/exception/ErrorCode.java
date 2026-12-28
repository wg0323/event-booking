package com.eventbooking.common.exception;

import lombok.Getter;

/**
 * 统一错误码。
 */
@Getter
public enum ErrorCode {

    OK("OK", "success", 200),

    VALIDATION_ERROR("VALIDATION_ERROR", "请求参数不合法", 400),
    IDEMPOTENCY_BAD_REQUEST("IDEMPOTENCY_BAD_REQUEST", "幂等请求头不合法", 400),
    IDEMPOTENCY_CONFLICT("IDEMPOTENCY_CONFLICT", "相同请求正在处理中，请稍后重试", 409),
    IDEMPOTENCY_RESULT_TOO_LARGE("IDEMPOTENCY_RESULT_TOO_LARGE", "首次结果未缓存，请通过查询接口确认业务状态", 409),
    IDEMPOTENCY_PAYLOAD_MISMATCH("IDEMPOTENCY_PAYLOAD_MISMATCH", "该 Idempotency-Key 已被不同请求使用", 422),

    UNAUTHORIZED("UNAUTHORIZED", "未登录或登录已失效", 401),
    FORBIDDEN("FORBIDDEN", "无权访问该资源", 403),
    NOT_FOUND("NOT_FOUND", "资源不存在", 404),
    CONFLICT("CONFLICT", "资源状态冲突", 409),
    INTERNAL_ERROR("INTERNAL_ERROR", "服务内部错误", 500),
    AUTH_SESSION_UNAVAILABLE("AUTH_SESSION_UNAVAILABLE", "登录会话校验服务暂不可用，请稍后重试", 503),
    REMOTE_SERVICE_ERROR("REMOTE_SERVICE_ERROR", "依赖服务暂不可用，请稍后重试", 503),

    AUTH_INVALID_CREDENTIALS("AUTH_INVALID_CREDENTIALS", "邮箱或密码错误", 401),
    AUTH_EMAIL_NOT_VERIFIED("AUTH_EMAIL_NOT_VERIFIED", "邮箱尚未验证，请先完成邮箱验证", 403),
    AUTH_EMAIL_ALREADY_REGISTERED("AUTH_EMAIL_ALREADY_REGISTERED", "该邮箱已注册", 409),
    AUTH_CODE_INVALID("AUTH_CODE_INVALID", "验证码错误", 400),
    AUTH_CODE_EXPIRED("AUTH_CODE_EXPIRED", "验证码已过期，请重新获取", 400),
    AUTH_CODE_ATTEMPTS_EXCEEDED("AUTH_CODE_ATTEMPTS_EXCEEDED", "验证码尝试次数过多，请重新获取", 429),
    AUTH_CODE_FREQUENT("AUTH_CODE_FREQUENT", "验证码发送过于频繁，请稍后再试", 429),
    AUTH_ACCOUNT_DISABLED("AUTH_ACCOUNT_DISABLED", "账号已被禁用", 403),
    AUTH_INVALID_TOKEN("AUTH_INVALID_TOKEN", "登录凭证无效或已过期", 401),
    AUTH_RATE_LIMITED("AUTH_RATE_LIMITED", "请求过于频繁，请稍后再试", 429),
    AUTH_OLD_PASSWORD_WRONG("AUTH_OLD_PASSWORD_WRONG", "原密码不正确", 400),
    EMAIL_SEND_FAILED("EMAIL_SEND_FAILED", "邮件发送失败，请稍后重试", 503),

    CATALOG_EVENT_NOT_FOUND("CATALOG_EVENT_NOT_FOUND", "活动不存在", 404),
    CATALOG_ORGANIZER_NOT_FOUND("CATALOG_ORGANIZER_NOT_FOUND", "主办方不存在", 404),
    CATALOG_TICKET_TYPE_UNAVAILABLE("CATALOG_TICKET_TYPE_UNAVAILABLE", "票档信息暂不可用", 503),

    SUBSCRIPTION_TARGET_NOT_FOUND("SUBSCRIPTION_TARGET_NOT_FOUND", "订阅目标不存在", 404),
    SUBSCRIPTION_TARGET_UNAVAILABLE("SUBSCRIPTION_TARGET_UNAVAILABLE", "该活动当前不可订阅", 409),
    SUBSCRIPTION_RULE_MANDATORY("SUBSCRIPTION_RULE_MANDATORY", "该提醒规则为必开项，不可关闭", 409),
    SUBSCRIPTION_NOT_FOUND("SUBSCRIPTION_NOT_FOUND", "订阅不存在", 404),
    SUBSCRIPTION_RULE_NOT_FOUND("SUBSCRIPTION_RULE_NOT_FOUND", "提醒规则不存在", 404),

    NOTIFICATION_NOT_FOUND("NOTIFICATION_NOT_FOUND", "通知不存在", 404),
    TICKET_TYPE_NOT_FOUND("TICKET_TYPE_NOT_FOUND", "票档不存在", 404);

    private final String code;
    private final String message;
    private final int httpStatus;

    ErrorCode(String code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public static ErrorCode fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ErrorCode value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
