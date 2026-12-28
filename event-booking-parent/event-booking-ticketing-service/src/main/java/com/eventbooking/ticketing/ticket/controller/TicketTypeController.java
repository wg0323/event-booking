package com.eventbooking.ticketing.ticket.controller;

import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.ticketing.ticket.service.TicketTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 票档公开只读接口。
 */
@Tag(name = "票档查询", description = "活动票档公开只读查询（阶段 1：不开放库存预占与下单）")
@RestController
@RequestMapping("/api/ticketing")
@RequiredArgsConstructor
public class TicketTypeController {

    private final TicketTypeService ticketTypeService;

    @Operation(summary = "查询活动票档列表", description = "返回指定活动启用中的票档，按价格升序；saleStatus 取值 NOT_ON_SALE/ON_SALE/SOLD_OUT/ENDED")
    @ApiResponse(responseCode = "200", description = "查询成功，返回票档列表（无票档时为空数组）")
    @GetMapping("/events/{eventId}/ticket-types")
    public Result<List<TicketTypeBriefDTO>> listByEvent(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId) {
        return Result.ok(ticketTypeService.listPublicByEvent(eventId));
    }
}
