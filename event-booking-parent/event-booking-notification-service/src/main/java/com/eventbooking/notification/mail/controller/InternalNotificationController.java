package com.eventbooking.notification.mail.controller;

import com.eventbooking.api.notification.EmailSendDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.notification.mail.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通知服务内部接口：事务邮件发送。
 */
@Tag(name = "通知内部接口", description = "服务间事务邮件发送（requestId 幂等），不经网关对外暴露")
@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {

    private final EmailService emailService;

    @Operation(summary = "发送事务邮件", description = "按模板渲染并发送验证码类事务邮件；相同 requestId 重复请求直接返回成功")
    @ApiResponse(responseCode = "200", description = "发送成功或已按 requestId 幂等忽略")
    @ApiResponse(responseCode = "503", description = "邮件发送失败，可稍后重试")
    @PostMapping("/email")
    public Result<Void> sendEmail(@RequestBody EmailSendDTO dto) {
        emailService.sendEmail(dto);
        return Result.ok();
    }
}
