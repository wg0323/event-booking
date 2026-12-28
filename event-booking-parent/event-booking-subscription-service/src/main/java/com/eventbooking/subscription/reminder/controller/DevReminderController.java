package com.eventbooking.subscription.reminder.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.subscription.reminder.service.ReminderScanService;
import com.eventbooking.subscription.subscription.vo.ReminderScanVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开发环境立即触发提醒扫描接口（仅 dev-actions.enabled=true 时注册）。
 */
@Tag(name = "提醒扫描开发入口", description = "仅开发环境启用：立即执行一次到期提醒扫描，便于验证提醒与通知闭环")
@RestController
@RequestMapping("/api/subscription/dev/reminders")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.dev-actions", name = "enabled", havingValue = "true")
public class DevReminderController {

    private final ReminderScanService reminderScanService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "立即扫描到期提醒", description = "仅开发环境启用。扫描到期 PENDING 任务，CAS 置 SENT 并写入通知请求 Outbox")
    @ApiResponse(responseCode = "200", description = "扫描完成，返回本次发送数量")
    @Idempotent
    @PostMapping("/scan")
    public Result<ReminderScanVO> scan(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        if (currentUserProvider.getUserId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        ReminderScanVO vo = new ReminderScanVO();
        vo.setSentCount(reminderScanService.scanDueReminders());
        return Result.ok(vo);
    }
}
