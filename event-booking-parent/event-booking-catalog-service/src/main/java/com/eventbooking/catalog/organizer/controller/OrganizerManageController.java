package com.eventbooking.catalog.organizer.controller;

import com.eventbooking.catalog.organizer.dto.OrganizerApplyDTO;
import com.eventbooking.catalog.organizer.dto.OrganizerUpdateDTO;
import com.eventbooking.catalog.organizer.dto.PayoutOnboardingDTO;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.catalog.organizer.vo.OrganizerAccountVO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 主办方账号与收款账户接口（当前登录用户）。
 */
@Tag(name = "主办方账号", description = "申请成为主办方、查看/修改资料、开通收款账户")
@RestController
@RequestMapping("/api/catalog/organizer")
@RequiredArgsConstructor
public class OrganizerManageController {

    private final OrganizerService organizerService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "申请成为主办方", description = "每个用户仅可申请一次，创建为 PENDING 状态；开发环境可用 dev 接口激活")
    @ApiResponse(responseCode = "200", description = "申请成功")
    @ApiResponse(responseCode = "409", description = "已提交过申请")
    @Idempotent
    @PostMapping("/applications")
    public Result<OrganizerAccountVO> apply(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody OrganizerApplyDTO dto) {
        return Result.ok(organizerService.applyOrganizer(currentUserId(), dto));
    }

    @Operation(summary = "查询我的主办方资料", description = "未申请时返回 404 CATALOG_ORGANIZER_NOT_FOUND_BY_USER")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "尚未申请成为主办方")
    @GetMapping("/me")
    public Result<OrganizerAccountVO> me() {
        return Result.ok(organizerService.getMyOrganizer(currentUserId()));
    }

    @Operation(summary = "修改我的主办方资料", description = "更新名称、简介、头像与联系邮箱")
    @ApiResponse(responseCode = "200", description = "修改成功")
    @Idempotent
    @PatchMapping("/me")
    public Result<OrganizerAccountVO> updateMe(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody OrganizerUpdateDTO dto) {
        return Result.ok(organizerService.updateMyOrganizer(currentUserId(), dto));
    }

    @Operation(summary = "开通收款账户", description = "主办方需为 ACTIVE；阶段 2 Mock 模式直接置为 ACTIVE 并允许收款，发布收费活动前必须完成")
    @ApiResponse(responseCode = "200", description = "开通成功")
    @ApiResponse(responseCode = "403", description = "主办方未通过审核")
    @Idempotent
    @PostMapping("/me/payout-account/onboarding")
    public Result<OrganizerAccountVO> onboardPayoutAccount(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody PayoutOnboardingDTO dto) {
        return Result.ok(organizerService.onboardPayoutAccount(currentUserId(), dto));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
