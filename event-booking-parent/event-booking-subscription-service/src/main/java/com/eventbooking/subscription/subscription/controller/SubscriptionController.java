package com.eventbooking.subscription.subscription.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.subscription.subscription.dto.RuleUpdateDTO;
import com.eventbooking.subscription.subscription.service.SubscriptionService;
import com.eventbooking.subscription.subscription.vo.SubscriberCountVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionListVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionStatusVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订阅与提醒规则接口。
 */
@Tag(name = "订阅与提醒", description = "活动/主办方订阅、订阅列表与状态、提醒规则配置与订阅者统计")
@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "订阅活动或主办方", description = "幂等：已生效返回原订阅；已取消则重新激活并按默认规则生成未来提醒任务；活动已取消不可订阅")
    @ApiResponse(responseCode = "200", description = "订阅成功，返回订阅详情与规则")
    @ApiResponse(responseCode = "404", description = "订阅目标不存在")
    @ApiResponse(responseCode = "409", description = "活动已取消，不可订阅")
    @Idempotent
    @PutMapping("/subscriptions/{targetType}/{targetId}")
    public Result<SubscriptionVO> subscribe(
            @Parameter(description = "目标类型：EVENT 或 ORGANIZER", required = true) @PathVariable String targetType,
            @Parameter(description = "目标 ID", required = true) @PathVariable Long targetId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(subscriptionService.subscribe(currentUserId(), targetType, targetId));
    }

    @Operation(summary = "取消订阅", description = "幂等：订阅置为 CANCELLED 并取消全部待发提醒任务")
    @ApiResponse(responseCode = "200", description = "取消成功")
    @DeleteMapping("/subscriptions/{targetType}/{targetId}")
    public Result<Void> unsubscribe(
            @Parameter(description = "目标类型：EVENT 或 ORGANIZER", required = true) @PathVariable String targetType,
            @Parameter(description = "目标 ID", required = true) @PathVariable Long targetId) {
        subscriptionService.unsubscribe(currentUserId(), targetType, targetId);
        return Result.ok();
    }

    @Operation(summary = "查询我的订阅列表", description = "仅返回生效中的订阅；按订阅时间倒序，由活动目录补齐目标快照，目录不可用时 target 为 null")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/subscriptions")
    public Result<SubscriptionListVO> list(
            @Parameter(description = "目标类型过滤：EVENT 或 ORGANIZER，不传返回全部", required = false)
            @RequestParam(required = false) String targetType) {
        return Result.ok(subscriptionService.listSubscriptions(currentUserId(), targetType));
    }

    @Operation(summary = "查询目标订阅状态", description = "供活动详情/主办方主页展示心形与订阅按钮；未订阅时 subscribed=false")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/subscriptions/status")
    public Result<SubscriptionStatusVO> status(
            @Parameter(description = "目标类型：EVENT 或 ORGANIZER", required = true) @RequestParam String targetType,
            @Parameter(description = "目标 ID", required = true) @RequestParam Long targetId) {
        return Result.ok(subscriptionService.status(currentUserId(), targetType, targetId));
    }

    @Operation(summary = "更新订阅提醒规则", description = "按 ruleCode+offsetMinutes 定位规则；EVENT_CHANGE/EVENT_CANCEL 为必开规则，传 false 返回 409；开关提醒规则时同步维护未来提醒任务")
    @ApiResponse(responseCode = "200", description = "更新成功，返回订阅详情与规则")
    @ApiResponse(responseCode = "404", description = "订阅或规则不存在")
    @ApiResponse(responseCode = "409", description = "必开规则不可关闭")
    @Idempotent
    @PatchMapping("/subscriptions/{subscriptionId}/rules")
    public Result<SubscriptionVO> updateRules(
            @Parameter(description = "订阅 ID", required = true) @PathVariable Long subscriptionId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody RuleUpdateDTO dto) {
        return Result.ok(subscriptionService.updateRules(currentUserId(), subscriptionId, dto));
    }

    @Operation(summary = "查询主办方订阅者数量", description = "公开只读统计，返回生效中的订阅者数量")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/organizers/{organizerId}/subscriber-count")
    public Result<SubscriberCountVO> subscriberCount(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId) {
        return Result.ok(subscriptionService.countOrganizerSubscribers(organizerId));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
