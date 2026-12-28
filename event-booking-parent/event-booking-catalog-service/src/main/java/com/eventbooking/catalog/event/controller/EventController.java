package com.eventbooking.catalog.event.controller;

import com.eventbooking.catalog.event.dto.EventQueryDTO;
import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.catalog.event.vo.EventDetailVO;
import com.eventbooking.catalog.event.vo.EventPageVO;
import com.eventbooking.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 活动公开发现接口。
 */
@Tag(name = "活动发现", description = "活动列表、搜索、筛选与详情查询（公开只读）")
@RestController
@RequestMapping("/api/catalog/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @Operation(summary = "查询活动列表/搜索活动", description = "公开只读。scope=upcoming 返回已发布未结束活动，按同城优先、推荐权重降序、开始时间升序稳定排序；q 为空不走全文检索；价格筛选按活动起价；分页使用游标")
    @ApiResponse(responseCode = "200", description = "查询成功，返回活动分页结果")
    @ApiResponse(responseCode = "400", description = "查询参数不合法")
    @GetMapping
    public Result<EventPageVO> list(@ParameterObject EventQueryDTO query) {
        return Result.ok(eventService.listEvents(query));
    }

    @Operation(summary = "查询活动详情", description = "公开只读。返回活动基础信息、主办方、票档摘要与价格区间；票档服务降级时 priceAvailable=false；已取消活动仍可查看状态与取消原因")
    @ApiResponse(responseCode = "200", description = "查询成功，返回活动详情")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @GetMapping("/{eventId}")
    public Result<EventDetailVO> detail(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId) {
        return Result.ok(eventService.getDetail(eventId));
    }
}
