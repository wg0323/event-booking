package com.eventbooking.catalog.event.controller;

import com.eventbooking.catalog.event.dto.OrganizerEventCancelDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventCreateDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventUpdateDTO;
import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.catalog.event.vo.EventDetailVO;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 主办方活动管理接口。
 */
@Tag(name = "主办方活动管理", description = "主办方创建草稿、编辑、发布与取消活动（取消走 Seata AT 停售）")
@RestController
@RequestMapping("/api/catalog/organizer/events")
@RequiredArgsConstructor
public class OrganizerEventController {

    private final EventService eventService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "查看主办方活动详情", description = "仅活动所属主办方可查看，含草稿状态活动")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "403", description = "无权查看该活动")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @GetMapping("/{eventId}")
    public Result<EventDetailVO> detail(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId) {
        return Result.ok(eventService.getOrganizerEvent(currentUserId(), eventId));
    }

    @Operation(summary = "创建活动草稿", description = "校验名称、分类、城市、起止时间与售卖时间；创建为 DRAFT 状态")
    @ApiResponse(responseCode = "200", description = "创建成功")
    @ApiResponse(responseCode = "400", description = "参数不合法")
    @ApiResponse(responseCode = "403", description = "主办方未通过审核")
    @Idempotent
    @PostMapping
    public Result<EventDetailVO> create(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody OrganizerEventCreateDTO dto) {
        return Result.ok(eventService.createOrganizerEvent(currentUserId(), dto));
    }

    @Operation(summary = "编辑活动", description = "草稿可直接编辑；已发布且未开始的活动修改核心字段将递增版本并发布 catalog.event.changed；开始后不可编辑")
    @ApiResponse(responseCode = "200", description = "修改成功")
    @ApiResponse(responseCode = "409", description = "活动当前状态不可编辑")
    @Idempotent
    @PatchMapping("/{eventId}")
    public Result<EventDetailVO> update(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody OrganizerEventUpdateDTO dto) {
        return Result.ok(eventService.updateOrganizerEvent(currentUserId(), eventId, dto));
    }

    @Operation(summary = "发布活动", description = "校验开始时间晚于当前、至少一个启用票档；收费活动要求收款账户 ACTIVE；发布写 catalog.event.published")
    @ApiResponse(responseCode = "200", description = "发布成功")
    @ApiResponse(responseCode = "409", description = "不满足发布条件")
    @Idempotent
    @PostMapping("/{eventId}/publish")
    public Result<EventDetailVO> publish(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(eventService.publishOrganizerEvent(currentUserId(), eventId));
    }

    @Operation(summary = "取消活动", description = "Seata AT 全局事务：catalog 置 CANCELLED 并写 catalog.event.cancelled，同时调用 ticketing 停售；任一失败整体回滚")
    @ApiResponse(responseCode = "200", description = "取消成功")
    @ApiResponse(responseCode = "409", description = "活动状态不可取消")
    @Idempotent
    @PostMapping("/{eventId}/cancel")
    public Result<EventDetailVO> cancel(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody OrganizerEventCancelDTO dto) {
        return Result.ok(eventService.cancelOrganizerEvent(currentUserId(), eventId, dto));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
