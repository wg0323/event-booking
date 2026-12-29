package com.eventbooking.catalog.organizer.controller;

import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.catalog.organizer.vo.OrganizerAccountVO;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开发环境主办方审核模拟接口（仅 dev-actions.enabled=true 时注册）。
 */
@Tag(name = "主办方开发动作", description = "仅开发环境启用：模拟主办方审核通过，便于阶段 2 联调发布活动与下单")
@RestController
@RequestMapping("/api/catalog/dev/organizers")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.dev-actions", name = "enabled", havingValue = "true")
public class DevOrganizerController {

    private final OrganizerService organizerService;

    @Operation(summary = "模拟主办方审核通过", description = "仅开发环境启用：将主办方状态置为 ACTIVE")
    @ApiResponse(responseCode = "200", description = "激活成功")
    @ApiResponse(responseCode = "404", description = "主办方不存在")
    @Idempotent
    @PostMapping("/{organizerId}/activate")
    public Result<OrganizerAccountVO> activate(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(organizerService.activateOrganizerForDev(organizerId));
    }
}
