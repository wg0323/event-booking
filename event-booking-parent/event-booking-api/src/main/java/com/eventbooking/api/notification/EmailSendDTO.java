package com.eventbooking.api.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 事务邮件发送请求（auth → notification 内部同步调用）。
 */
@Data
@Schema(description = "事务邮件发送请求")
public class EmailSendDTO {

    @Schema(description = "请求幂等 ID", example = "reg-6f1c2c8e")
    private String requestId;

    @Schema(description = "收件邮箱", example = "linxiao@example.com")
    private String to;

    @Schema(description = "邮件模板编码：VERIFY_EMAIL / RESET_PASSWORD", example = "VERIFY_EMAIL")
    private String templateCode;

    @Schema(description = "模板变量（含验证码等，禁止落日志）")
    private Map<String, String> variables;
}
