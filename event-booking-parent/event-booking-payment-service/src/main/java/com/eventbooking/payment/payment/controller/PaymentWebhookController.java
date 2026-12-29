package com.eventbooking.payment.payment.controller;

import com.eventbooking.common.result.Result;
import com.eventbooking.payment.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 支付渠道异步通知入口（公开白名单，由 payment-service 验签，不走用户 JWT 与幂等头）。
 */
@Tag(name = "支付回调", description = "微信/支付宝异步通知入口：验签、去重、金额币种校验与幂等推进")
@RestController
@RequestMapping("/api/payment/webhooks")
@RequiredArgsConstructor
public class PaymentWebhookController {

    private final PaymentService paymentService;

    @Operation(summary = "接收支付/退款异步通知", description = "provider 取 wechat 或 alipay；先验签与去重，再推进支付/退款状态；重复通知返回成功")
    @ApiResponse(responseCode = "200", description = "通知已接收")
    @ApiResponse(responseCode = "400", description = "通知格式非法")
    @ApiResponse(responseCode = "401", description = "验签失败")
    @PostMapping("/{provider}")
    public Result<Void> webhook(
            @Parameter(description = "渠道标识：wechat 或 alipay", required = true)
            @PathVariable String provider,
            @RequestHeader Map<String, String> headers,
            @RequestBody String body) {
        paymentService.handleWebhook(provider, headers, body);
        return Result.ok();
    }
}
