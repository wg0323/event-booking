package com.eventbooking.catalog.organizer.controller;

import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.catalog.event.vo.EventPageVO;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.catalog.organizer.vo.OrganizerVO;
import com.eventbooking.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 主办方主页公开接口。
 */
@Tag(name = "主办方主页", description = "主办方资料与已发布活动列表（公开只读）")
@RestController
@RequestMapping("/api/catalog/organizers")
@RequiredArgsConstructor
public class OrganizerController {

    private final OrganizerService organizerService;
    private final EventService eventService;

    @Operation(summary = "查询主办方主页资料", description = "返回主办方名称、简介、头像、状态与已发布未结束活动数量")
    @ApiResponse(responseCode = "200", description = "查询成功，返回主办方资料")
    @ApiResponse(responseCode = "404", description = "主办方不存在")
    @GetMapping("/{organizerId}")
    public Result<OrganizerVO> detail(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId) {
        return Result.ok(organizerService.getOrganizer(organizerId));
    }

    @Operation(summary = "查询主办方活动列表", description = "公开只读；scope=upcoming 返回已发布未结束活动，scope=past 返回往期活动")
    @ApiResponse(responseCode = "200", description = "查询成功，返回活动分页结果")
    @ApiResponse(responseCode = "404", description = "主办方不存在")
    @GetMapping("/{organizerId}/events")
    public Result<EventPageVO> events(
            @Parameter(description = "主办方 ID", required = true) @PathVariable Long organizerId,
            @Parameter(description = "范围：upcoming-即将开始（默认），past-往期活动", required = false)
            @RequestParam(required = false, defaultValue = "upcoming") String scope,
            @Parameter(description = "分页游标，首次不传", required = false)
            @RequestParam(required = false) String cursor,
            @Parameter(description = "每页条数，默认 10，最大 50", required = false)
            @RequestParam(required = false) Integer limit) {
        return Result.ok(eventService.listOrganizerEvents(organizerId, scope, cursor, limit));
    }
}
