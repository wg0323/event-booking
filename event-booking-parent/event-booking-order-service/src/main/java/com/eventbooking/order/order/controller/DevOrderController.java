package com.eventbooking.order.order.controller;

import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.order.order.dto.DevRefundDTO;
import com.eventbooking.order.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 开发环境订单运维模拟接口（仅 dev-actions.enabled=true 时注册）。
 */
@Tag(name = "订单开发动作", description = "仅开发环境启用：触发运营全额退款、模拟订单过期与关单扫描，验证退款 Saga 与超时释放")
@RestController
@RequestMapping("/api/order/dev")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.dev-actions", name = "enabled", havingValue = "true")
public class DevOrderController {

    private final OrderService orderService;

    @Operation(summary = "运营对单个订单发起全额退款", description = "仅开发环境启用。对已支付订单启动 orderRefundSaga 全额退款编排，返回退款单号")
    @ApiResponse(responseCode = "200", description = "退款 Saga 已启动")
    @ApiResponse(responseCode = "409", description = "订单状态不允许退款")
    @Idempotent
    @PostMapping("/orders/{orderId}/refund")
    public Result<Map<String, Object>> refund(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody DevRefundDTO dto) {
        String reasonCode = dto == null || dto.getReasonCode() == null || dto.getReasonCode().isBlank()
                ? "OPS_REFUND" : dto.getReasonCode().trim();
        String refundNo = orderService.startRefund(orderId, reasonCode, "OPS");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", orderId);
        data.put("refundNo", refundNo);
        return Result.ok(data);
    }

    @Operation(summary = "模拟订单支付过期", description = "仅开发环境启用：将待支付订单的支付截止时间改为已过期，供超时关单扫描验证")
    @ApiResponse(responseCode = "200", description = "设置成功")
    @Idempotent
    @PostMapping("/orders/{orderId}/force-expire")
    public Result<Map<String, Object>> forceExpire(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        orderService.forceExpireForDev(orderId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", orderId);
        data.put("expired", true);
        return Result.ok(data);
    }

    @Operation(summary = "立即执行订单定时任务", description = "仅开发环境启用：立即执行一次超时关单扫描与未完成预占订单核对")
    @ApiResponse(responseCode = "200", description = "执行成功")
    @Idempotent
    @PostMapping("/jobs/run")
    public Result<Map<String, Object>> runJobs(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        orderService.closeExpiredOrders();
        orderService.reconcilePendingOrders();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("triggered", true);
        data.put("time", LocalDateTime.now().toString());
        return Result.ok(data);
    }
}
