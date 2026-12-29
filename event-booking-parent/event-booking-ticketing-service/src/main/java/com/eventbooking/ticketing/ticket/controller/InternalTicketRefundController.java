package com.eventbooking.ticketing.ticket.controller;

import com.eventbooking.api.ticketing.TicketRefundRequestDTO;
import com.eventbooking.api.ticketing.TicketRefundResultDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.ticketing.ticket.service.TicketIssueService;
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

/**
 * 退款作废票券与库存回库内部接口（order 退款 Saga 调用）。
 */
@Tag(name = "票务内部退款接口", description = "退款成功后作废票券、扣减已售库存并按可售条件回补库存，不经网关对外暴露")
@RestController
@RequestMapping("/internal/ticketing/refunds")
@RequiredArgsConstructor
public class InternalTicketRefundController {

    private final TicketIssueService ticketIssueService;

    @Operation(summary = "作废票券并处理库存回库", description = "单本地事务完成：票券置 REFUNDED、预占 CONFIRMED→REFUNDED、sold_stock 扣减；仍在售时 isStockReturned=true 并写 stock.returned 事件；按 refundNo 幂等")
    @ApiResponse(responseCode = "200", description = "处理成功")
    @PostMapping("/void-and-return-stock")
    public Result<TicketRefundResultDTO> voidAndReturnStock(@RequestBody TicketRefundRequestDTO request) {
        return Result.ok(ticketIssueService.voidAndReturnStock(request));
    }

    @Operation(summary = "查询订单退款作废结果", description = "按订单 ID 返回是否已作废及是否回库")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/orders/{orderId}")
    public Result<TicketRefundResultDTO> getByOrderId(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId) {
        return Result.ok(ticketIssueService.getRefundResult(orderId));
    }
}
