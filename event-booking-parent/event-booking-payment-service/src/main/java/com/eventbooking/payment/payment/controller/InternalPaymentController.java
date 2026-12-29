package com.eventbooking.payment.payment.controller;

import com.eventbooking.api.payment.PaymentCreateDTO;
import com.eventbooking.api.payment.PaymentCreateResultDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.payment.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 支付单创建内部接口（order 调用）。
 */
@Tag(name = "支付内部接口", description = "服务间创建支付单并获取客户端调起参数，不经网关对外暴露")
@RestController
@RequestMapping("/internal/payments")
@RequiredArgsConstructor
public class InternalPaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "创建支付单", description = "按幂等键幂等；调用渠道下单并返回客户端调起参数；零金额支付单直接置为 SUCCEEDED")
    @ApiResponse(responseCode = "200", description = "创建成功")
    @PostMapping
    public Result<PaymentCreateResultDTO> createPayment(@RequestBody PaymentCreateDTO request) {
        return Result.ok(paymentService.createPayment(request));
    }
}
