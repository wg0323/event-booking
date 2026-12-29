package com.eventbooking.payment.payment.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.payment.gateway.MockControlService;
import com.eventbooking.payment.gateway.MockPaymentGateway;
import com.eventbooking.payment.gateway.PaymentGateway;
import com.eventbooking.payment.payment.dto.MockNotifyDTO;
import com.eventbooking.payment.payment.dto.MockRefundBehaviorDTO;
import com.eventbooking.payment.payment.dto.MockStateDTO;
import com.eventbooking.payment.payment.entity.PaymentTransaction;
import com.eventbooking.payment.payment.service.PaymentService;
import com.eventbooking.payment.refund.service.RefundService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mock 支付开发控制接口：模拟渠道异步通知、内部状态与退款行为（仅开发/测试开启）。
 */
@Slf4j
@Tag(name = "Mock 支付开发接口", description = "仅开发环境启用：模拟渠道回调、查单状态与退款行为，验证幂等/乱序/金额不符/补偿/失败退款")
@RestController
@RequestMapping("/api/payment/dev/mock")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.payment.mock", name = "enabled", havingValue = "true")
public class DevPaymentController {

    private static final DateTimeFormatter UTC_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final PaymentService paymentService;
    private final RefundService refundService;
    private final PaymentGateway paymentGateway;
    private final MockControlService mockControlService;
    private final ObjectMapper objectMapper;

    @Value("${server.port:8087}")
    private int serverPort;

    @Operation(summary = "模拟渠道支付通知", description = "按交易金额与 outcome 构造通知体并真实签名后 POST 本服务统一 webhook 入口，返回 webhook 响应")
    @ApiResponse(responseCode = "200", description = "通知已发送并返回处理结果")
    @Idempotent
    @PostMapping("/payments/{paymentNo}/notify")
    public Result<Map<String, Object>> sendPaymentNotification(
            @Parameter(description = "支付单号", required = true) @PathVariable String paymentNo,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody MockNotifyDTO dto) {
        MockPaymentGateway mockGateway = requireMockGateway();
        PaymentTransaction transaction = paymentService.findByPaymentNo(paymentNo);
        if (transaction == null) {
            throw new BizException(ErrorCode.PAYMENT_NOT_FOUND);
        }
        String outcome = dto.getOutcome() == null ? "" : dto.getOutcome().trim().toUpperCase();
        String eventType;
        BigDecimal amount = transaction.getAmount();
        if ("SUCCESS".equals(outcome)) {
            eventType = "PAYMENT_SUCCESS";
        } else if ("FAIL".equals(outcome)) {
            eventType = "PAYMENT_FAILED";
        } else if ("AMOUNT_MISMATCH".equals(outcome)) {
            eventType = "PAYMENT_SUCCESS";
            amount = transaction.getAmount().add(new BigDecimal("1.00"));
        } else {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "outcome 仅支持 SUCCESS、FAIL 或 AMOUNT_MISMATCH");
        }
        String eventId = dto.getEventId() == null || dto.getEventId().isBlank()
                ? UUID.randomUUID().toString() : dto.getEventId().trim();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", eventId);
        payload.put("eventType", eventType);
        payload.put("paymentNo", transaction.getPaymentNo());
        payload.put("providerPaymentId", transaction.getProviderPaymentId() == null
                ? "MOCK_" + transaction.getPaymentNo() : transaction.getProviderPaymentId());
        payload.put("amount", amount.toPlainString());
        payload.put("currency", transaction.getCurrency());
        payload.put("occurredAt", LocalDateTime.now(ZoneOffset.UTC).format(UTC_FORMATTER));
        return Result.ok(postWebhook(mockGateway, transaction.getProvider(), eventId, eventType, payload));
    }

    @Operation(summary = "设置 Mock 渠道内部支付状态", description = "不发送通知，仅修改 Mock 渠道内部状态；随后由主动查单补偿任务或手动触发同步推进")
    @ApiResponse(responseCode = "200", description = "设置成功")
    @Idempotent
    @PostMapping("/payments/{paymentNo}/state")
    public Result<Map<String, Object>> setPaymentState(
            @Parameter(description = "支付单号", required = true) @PathVariable String paymentNo,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody MockStateDTO dto) {
        PaymentTransaction transaction = paymentService.findByPaymentNo(paymentNo);
        if (transaction == null) {
            throw new BizException(ErrorCode.PAYMENT_NOT_FOUND);
        }
        String state = dto.getState() == null ? "" : dto.getState().trim().toUpperCase();
        if (!"SUCCESS".equals(state) && !"FAIL".equals(state)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "state 仅支持 SUCCESS 或 FAIL");
        }
        mockControlService.setPayState(paymentNo, state);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("paymentNo", paymentNo);
        data.put("state", state);
        return Result.ok(data);
    }

    @Operation(summary = "设置 Mock 退款行为", description = "按订单设置退款行为：SUCCEED 立即成功、ALWAYS_FAIL 始终失败、SLOW_SUCCESS 首次查询后退款成功")
    @ApiResponse(responseCode = "200", description = "设置成功")
    @Idempotent
    @PostMapping("/refund-behaviors")
    public Result<Map<String, Object>> setRefundBehavior(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody MockRefundBehaviorDTO dto) {
        String mode = dto.getMode() == null ? "" : dto.getMode().trim().toUpperCase();
        if (!MockControlService.REFUND_MODE_SUCCEED.equals(mode)
                && !MockControlService.REFUND_MODE_ALWAYS_FAIL.equals(mode)
                && !MockControlService.REFUND_MODE_SLOW_SUCCESS.equals(mode)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "mode 仅支持 SUCCEED、ALWAYS_FAIL 或 SLOW_SUCCESS");
        }
        mockControlService.setRefundMode(dto.getOrderId(), mode);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", dto.getOrderId());
        data.put("mode", mode);
        return Result.ok(data);
    }

    @Operation(summary = "手动触发一次查单补偿", description = "立即执行支付主动查单与退款状态查询补偿任务，便于测试验证")
    @ApiResponse(responseCode = "200", description = "触发成功")
    @Idempotent
    @PostMapping("/sync")
    public Result<Map<String, Object>> triggerSync(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        paymentService.syncPendingPayments();
        refundService.syncPendingRefunds();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("triggered", true);
        return Result.ok(data);
    }

    @Operation(summary = "重置 Mock 控制状态", description = "清空 Mock 渠道内存中的支付/退款状态与行为配置")
    @ApiResponse(responseCode = "200", description = "重置成功")
    @Idempotent
    @PostMapping("/reset")
    public Result<Map<String, Object>> reset(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        mockControlService.reset();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reset", true);
        return Result.ok(data);
    }

    private MockPaymentGateway requireMockGateway() {
        if (!(paymentGateway instanceof MockPaymentGateway mockGateway)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "当前未启用 Mock 支付网关");
        }
        return mockGateway;
    }

    private Map<String, Object> postWebhook(MockPaymentGateway mockGateway, String provider, String eventId,
                                            String eventType, Map<String, Object> payload) {
        String body;
        try {
            body = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("序列化 Mock 通知失败", e);
        }
        String signature = mockGateway.sign(body);
        String url = "http://127.0.0.1:" + serverPort + "/api/payment/webhooks/" + provider.toLowerCase();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("X-Mock-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("eventId", eventId);
            data.put("eventType", eventType);
            data.put("paymentNo", payload.get("paymentNo"));
            data.put("httpStatus", response.statusCode());
            data.put("responseBody", response.body());
            return data;
        } catch (Exception e) {
            log.error("发送 Mock 支付通知失败 eventId={}", eventId, e);
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, "Mock 通知发送失败");
        }
    }
}
