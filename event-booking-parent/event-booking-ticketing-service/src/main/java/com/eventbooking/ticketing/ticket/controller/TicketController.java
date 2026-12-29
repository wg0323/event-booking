package com.eventbooking.ticketing.ticket.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.ticketing.ticket.service.TicketIssueService;
import com.eventbooking.ticketing.ticket.vo.TicketVO;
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

import java.util.List;

/**
 * 用户票券查询接口。
 */
@Tag(name = "我的票券", description = "当前登录用户查看已出票票券与订单票券")
@RestController
@RequestMapping("/api/ticketing")
@RequiredArgsConstructor
public class TicketController {

    private final TicketIssueService ticketIssueService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "查询我的票券列表", description = "按票券 ID 倒序返回当前用户票券，支持状态过滤与游标分页；返回签名票码 ticketCode")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/users/me/tickets")
    public Result<List<TicketVO>> myTickets(
            @Parameter(description = "票券状态过滤：VALID/USED/REFUNDED/VOID", required = false)
            @RequestParam(required = false) String status,
            @Parameter(description = "分页游标，上一页最后一张票券 ID", required = false)
            @RequestParam(required = false) String cursor,
            @Parameter(description = "每页条数，默认 20，最大 50", required = false)
            @RequestParam(required = false) Integer limit) {
        return Result.ok(ticketIssueService.listMyTickets(currentUserId(), status, cursor, limit));
    }

    @Operation(summary = "查询票券详情", description = "仅可查看本人票券；重复查看不改变票券状态")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "票券不存在")
    @GetMapping("/tickets/{ticketId}")
    public Result<TicketVO> ticketDetail(
            @Parameter(description = "票券 ID", required = true) @PathVariable Long ticketId) {
        return Result.ok(ticketIssueService.getMyTicket(currentUserId(), ticketId));
    }

    @Operation(summary = "查询订单票券", description = "仅返回当前用户在该订单下的票券；无票券时返回空数组")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/orders/{orderId}/tickets")
    public Result<List<TicketVO>> orderTickets(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId) {
        return Result.ok(ticketIssueService.listByOrder(currentUserId(), orderId));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
