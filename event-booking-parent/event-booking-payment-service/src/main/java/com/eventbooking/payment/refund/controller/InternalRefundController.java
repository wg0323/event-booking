package com.eventbooking.payment.refund.controller;

import com.eventbooking.api.payment.RefundResultDTO;
import com.eventbooking.api.payment.RefundSubmitDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.payment.refund.service.RefundService;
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
 * 退款内部接口（order 退款 Saga 调用）。
 */
@Tag(name = "退款内部接口", description = "服务间提交退款与查询退款结果，不经网关对外暴露")
@RestController
@RequestMapping("/internal/refunds")
@RequiredArgsConstructor
public class InternalRefundController {

    private final RefundService refundService;

    @Operation(summary = "提交退款", description = "按 refundNo 幂等；校验可退金额后创建退款记录并提交渠道；返回当前退款状态（PROCESSING/SUCCEEDED/FAILED）")
    @ApiResponse(responseCode = "200", description = "提交成功")
    @PostMapping
    public Result<RefundResultDTO> submitRefund(@RequestBody RefundSubmitDTO request) {
        return Result.ok(refundService.submitRefund(request));
    }

    @Operation(summary = "查询退款结果", description = "返回退款单当前状态；处理中的退款会主动向渠道查单推进")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "退款单不存在")
    @GetMapping("/{refundNo}")
    public Result<RefundResultDTO> getRefund(
            @Parameter(description = "退款单号", required = true) @PathVariable String refundNo) {
        return Result.ok(refundService.getRefund(refundNo));
    }
}
