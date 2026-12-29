package com.eventbooking.catalog.event.controller;

import com.eventbooking.api.catalog.EventBatchQueryDTO;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.catalog.OrganizerBatchQueryDTO;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 活动目录内部只读接口（供订阅、提醒、通知渲染使用）。
 */
@Tag(name = "活动目录内部接口", description = "服务间只读查询活动/主办方快照，不经网关对外暴露")
@RestController
@RequestMapping("/internal/catalog")
@RequiredArgsConstructor
public class InternalCatalogController {

    private final EventService eventService;
    private final OrganizerService organizerService;

    @Operation(summary = "获取活动快照", description = "按活动 ID 返回标题、时间、售卖时间、版本号、封面等快照字段；不存在返回 404")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @GetMapping("/events/{eventId}/snapshot")
    public Result<EventSnapshotDTO> eventSnapshot(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId) {
        return Result.ok(eventService.getSnapshot(eventId));
    }

    @Operation(summary = "批量获取活动快照", description = "按活动 ID 列表批量返回快照，保持入参顺序并忽略不存在的活动")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @PostMapping("/events/batch")
    public Result<List<EventSnapshotDTO>> batchEventSnapshots(@RequestBody EventBatchQueryDTO query) {
        return Result.ok(eventService.batchSnapshots(query == null ? null : query.getEventIds()));
    }

    @Operation(summary = "获取主办方简要信息", description = "按主办方 ID 返回名称、简介、头像与状态；不存在返回 404")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "主办方不存在")
    @GetMapping("/organizers/{organizerId}/brief")
    public Result<OrganizerBriefDTO> organizerBrief(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId) {
        return Result.ok(organizerService.getBrief(organizerId));
    }

    @Operation(summary = "批量获取主办方简要信息", description = "按主办方 ID 列表批量返回简要信息")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @PostMapping("/organizers/batch")
    public Result<List<OrganizerBriefDTO>> batchOrganizerBriefs(@RequestBody OrganizerBatchQueryDTO query) {
        return Result.ok(organizerService.batchGetBriefs(query == null ? null : query.getOrganizerIds()));
    }

    @Operation(summary = "按用户查询主办方", description = "返回该用户的主办方简要信息；未申请返回 404")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "尚未申请成为主办方")
    @GetMapping("/organizers/by-user/{userId}")
    public Result<OrganizerBriefDTO> organizerByUser(
            @Parameter(description = "用户 ID", required = true) @PathVariable Long userId) {
        OrganizerProfile profile = organizerService.requireByUserId(userId);
        return Result.ok(organizerService.getBrief(profile.getId()));
    }

    @Operation(summary = "校验主办方归属", description = "判断指定用户是否为主办方所属用户")
    @ApiResponse(responseCode = "200", description = "校验成功")
    @GetMapping("/organizers/{organizerId}/owner")
    public Result<Boolean> organizerOwner(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId,
            @Parameter(description = "用户 ID", required = true)
            @org.springframework.web.bind.annotation.RequestParam("userId") Long userId) {
        OrganizerProfile profile = organizerService.requireProfile(organizerId);
        return Result.ok(profile.getUserId() != null && profile.getUserId().equals(userId));
    }
}
