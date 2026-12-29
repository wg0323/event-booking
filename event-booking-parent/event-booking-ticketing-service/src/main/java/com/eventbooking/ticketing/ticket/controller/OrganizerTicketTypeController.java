package com.eventbooking.ticketing.ticket.controller;

import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.ticketing.ticket.dto.TicketTypeCreateDTO;
import com.eventbooking.ticketing.ticket.dto.TicketTypeUpdateDTO;
import com.eventbooking.ticketing.ticket.service.TicketTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 主办方票档管理接口。
 */
@Tag(name = "主办方票档管理", description = "主办方配置活动票档：新建、修改、启停（已售票档仅可停售）")
@RestController
@RequestMapping("/api/ticketing/organizer/events/{eventId}/ticket-types")
@RequiredArgsConstructor
public class OrganizerTicketTypeController {

    private final TicketTypeService ticketTypeService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "查询活动全部票档", description = "活动所属主办方查看自己活动的票档（含停用票档与剩余库存）")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "403", description = "无权管理该活动票档")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @GetMapping
    public Result<List<TicketTypeBriefDTO>> list(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId) {
        return Result.ok(ticketTypeService.listOrganizer(currentUserId(), eventId));
    }

    @Operation(summary = "新建票档", description = "校验名称、价格、库存、限购与售卖时间；仅活动所属主办方可操作")
    @ApiResponse(responseCode = "200", description = "创建成功，返回票档")
    @ApiResponse(responseCode = "400", description = "参数不合法")
    @ApiResponse(responseCode = "403", description = "无权管理该活动票档")
    @Idempotent
    @PostMapping
    public Result<TicketTypeBriefDTO> create(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody TicketTypeCreateDTO dto) {
        return Result.ok(ticketTypeService.create(currentUserId(), eventId, dto));
    }

    @Operation(summary = "修改票档", description = "可修改名称、说明、价格、库存、限购、售卖时间与启停状态；已售票档停售请将状态置为 INACTIVE")
    @ApiResponse(responseCode = "200", description = "修改成功，返回票档")
    @ApiResponse(responseCode = "400", description = "参数不合法")
    @ApiResponse(responseCode = "404", description = "票档不存在")
    @ApiResponse(responseCode = "403", description = "无权管理该活动票档")
    @Idempotent
    @PatchMapping("/{ticketTypeId}")
    public Result<TicketTypeBriefDTO> update(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "票档 ID", required = true) @PathVariable Long ticketTypeId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody TicketTypeUpdateDTO dto) {
        return Result.ok(ticketTypeService.update(currentUserId(), eventId, ticketTypeId, dto));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
