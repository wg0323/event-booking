package com.eventbooking.ticketing.ticket.controller;

import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeSummaryQueryDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.ticketing.ticket.service.TicketTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 票档内部只读接口（catalog 批量摘要查询）。
 */
@Tag(name = "票档内部接口", description = "服务间批量查询活动票档摘要，不经网关对外暴露")
@RestController
@RequestMapping("/internal/ticket-types")
@RequiredArgsConstructor
public class InternalTicketTypeController {

    private final TicketTypeService ticketTypeService;

    @Operation(summary = "批量查询活动票档摘要", description = "按活动 ID 批量返回起价、最高价与启用票档列表；无启用票档的活动不返回条目")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @PostMapping("/summaries")
    public Result<List<EventTicketTypeSummaryDTO>> summaries(@RequestBody TicketTypeSummaryQueryDTO query) {
        return Result.ok(ticketTypeService.listSummaries(query == null ? null : query.getEventIds()));
    }
}
