package com.eventbooking.catalog.event.controller;

import com.eventbooking.catalog.event.dto.DevSimulateDTO;
import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开发环境业务动作模拟接口（仅 dev-actions.enabled=true 时注册，用于验证订阅提醒与 Outbox 事件闭环）。
 */
@Tag(name = "开发动作模拟", description = "仅开发环境启用：通过正常应用服务修改活动并产生真实 Outbox 事件，绝不直接改库模拟事件")
@RestController
@RequestMapping("/api/catalog/dev/events")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.dev-actions", name = "enabled", havingValue = "true")
public class DevEventController {

    private final EventService eventService;

    @Operation(summary = "模拟活动变更或取消", description = "仅开发环境启用。action=CHANGE 修改标题/时间/售卖时间并递增版本号，发布 catalog.event.changed；action=CANCEL 置为 CANCELLED 并发布 catalog.event.cancelled")
    @ApiResponse(responseCode = "200", description = "模拟成功，事件已写入 Outbox 等待投递")
    @ApiResponse(responseCode = "400", description = "参数不合法")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @Idempotent
    @PostMapping("/{eventId}/simulate")
    public Result<Void> simulate(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody DevSimulateDTO dto) {
        eventService.simulate(eventId, dto);
        return Result.ok();
    }
}
