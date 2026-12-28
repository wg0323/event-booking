package com.eventbooking.notification.notification.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.notification.notification.service.NotificationService;
import com.eventbooking.notification.notification.vo.NotificationPageVO;
import com.eventbooking.notification.notification.vo.ReadAllVO;
import com.eventbooking.notification.notification.vo.UnreadCountVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内通知接口。
 */
@Tag(name = "站内通知", description = "通知列表、未读数、单条已读与全部已读（仅当前登录用户）")
@RestController
@RequestMapping("/api/notification/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "分页查询通知列表", description = "按创建时间倒序游标分页；支持只查未读；返回当前用户未读总数")
    @ApiResponse(responseCode = "200", description = "查询成功，返回通知分页结果")
    @ApiResponse(responseCode = "400", description = "分页参数不合法")
    @GetMapping
    public Result<NotificationPageVO> list(
            @Parameter(description = "分页游标（上一页最后一条通知 ID），首次不传", required = false)
            @RequestParam(required = false) String cursor,
            @Parameter(description = "每页条数，默认 20，最大 50", required = false)
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "是否只看未读通知，默认 false", required = false)
            @RequestParam(required = false, defaultValue = "false") Boolean unreadOnly) {
        return Result.ok(notificationService.list(currentUserId(), cursor, limit, unreadOnly));
    }

    @Operation(summary = "查询未读通知数量", description = "返回当前登录用户的未读通知总数")
    @ApiResponse(responseCode = "200", description = "查询成功，返回未读数量")
    @GetMapping("/unread-count")
    public Result<UnreadCountVO> unreadCount() {
        return Result.ok(notificationService.unreadCount(currentUserId()));
    }

    @Operation(summary = "将单条通知标记为已读", description = "仅当前用户的通知可操作；已读状态幂等")
    @ApiResponse(responseCode = "200", description = "标记成功")
    @ApiResponse(responseCode = "404", description = "通知不存在或不属于当前用户")
    @Idempotent
    @PostMapping("/{notificationId}/read")
    public Result<Void> markRead(
            @Parameter(description = "通知 ID", required = true) @PathVariable Long notificationId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        notificationService.markRead(currentUserId(), notificationId);
        return Result.ok();
    }

    @Operation(summary = "将全部通知标记为已读", description = "将当前用户所有未读通知置为已读")
    @ApiResponse(responseCode = "200", description = "标记成功，返回本次更新数量")
    @Idempotent
    @PostMapping("/read-all")
    public Result<ReadAllVO> markAllRead(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(notificationService.markAllRead(currentUserId()));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
