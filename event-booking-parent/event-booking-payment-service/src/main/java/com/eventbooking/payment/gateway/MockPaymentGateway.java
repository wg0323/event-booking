package com.eventbooking.payment.gateway;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 开发期 Mock 支付网关：实现同一 PaymentGateway 接口，provider 仍取 WECHAT/ALIPAY，
 * 通知以 HMAC 签名并经统一 webhook 验签路径处理。
 */
@Slf4j
public class MockPaymentGateway implements PaymentGateway {

    private static final String HEADER_SIGNATURE = "X-Mock-Signature";

    private final MockControlService mockControlService;
    private final ObjectMapper objectMapper;
    private final String signingSecret;

    public MockPaymentGateway(MockControlService mockControlService, ObjectMapper objectMapper,
                              String configuredSecret, String jwtSecret) {
        this.mockControlService = mockControlService;
        this.objectMapper = objectMapper;
        if (configuredSecret != null && !configuredSecret.isBlank()) {
            this.signingSecret = configuredSecret;
        } else if (jwtSecret != null && !jwtSecret.isBlank()) {
            this.signingSecret = jwtSecret + ":mock-payment-webhook";
        } else {
            throw new IllegalStateException("Mock 支付网关缺少签名密钥配置");
        }
    }

    @Override
    public boolean isMock() {
        return true;
    }

    @Override
    public GatewayCreateResult createPayment(String provider, GatewayPaymentRequest request) {
        mockControlService.setPayState(request.getPaymentNo(), "PROCESSING");
        GatewayCreateResult result = new GatewayCreateResult();
        result.setProviderTradeNo("MOCK_" + request.getPaymentNo());
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("mock", "true");
        payload.put("provider", provider);
        payload.put("paymentNo", request.getPaymentNo());
        payload.put("orderNo", request.getOrderNo());
        payload.put("amount", request.getAmount().toPlainString());
        payload.put("currency", request.getCurrency());
        result.setClientPayload(payload);
        return result;
    }

    @Override
    public GatewayPaymentState queryPayment(PaymentTransactionView payment) {
        String state = mockControlService.getPayState(payment.getPaymentNo());
        return switch (state) {
            case "SUCCESS" -> GatewayPaymentState.SUCCESS;
            case "FAIL" -> GatewayPaymentState.FAIL;
            case "CLOSED" -> GatewayPaymentState.CLOSED;
            default -> GatewayPaymentState.PROCESSING;
        };
    }

    @Override
    public GatewayRefundResult refund(PaymentTransactionView payment, BigDecimal amount, String refundNo,
                                      String reasonCode) {
        String mode = mockControlService.getRefundMode(payment.getOrderId());
        GatewayRefundResult result = new GatewayRefundResult();
        result.setProviderRefundId("MOCKRF_" + refundNo);
        if (MockControlService.REFUND_MODE_ALWAYS_FAIL.equals(mode)) {
            mockControlService.putRefundState(refundNo, mode, "FAILED");
            result.setStatus("FAILED");
            result.setFailureCode("MOCK_REFUND_FAILED");
            return result;
        }
        if (MockControlService.REFUND_MODE_SLOW_SUCCESS.equals(mode)) {
            mockControlService.putRefundState(refundNo, mode, "PROCESSING");
            result.setStatus("PROCESSING");
            return result;
        }
        mockControlService.putRefundState(refundNo, mode, "SUCCEEDED");
        result.setStatus("SUCCEEDED");
        return result;
    }

    @Override
    public GatewayRefundResult queryRefund(PaymentTransactionView payment, String refundNo) {
        GatewayRefundResult result = new GatewayRefundResult();
        result.setProviderRefundId("MOCKRF_" + refundNo);
        String mode = mockControlService.getRefundModeByNo(refundNo);
        String state = mockControlService.getRefundState(refundNo);
        if ("PROCESSING".equals(state) && MockControlService.REFUND_MODE_SLOW_SUCCESS.equals(mode)) {
            int count = mockControlService.incrementRefundQueryCount(refundNo);
            if (count >= 1) {
                mockControlService.putRefundState(refundNo, mode, "SUCCEEDED");
                state = "SUCCEEDED";
            }
        }
        if ("FAILED".equals(state)) {
            result.setStatus("FAILED");
            result.setFailureCode("MOCK_REFUND_FAILED");
        } else if ("SUCCEEDED".equals(state)) {
            result.setStatus("SUCCEEDED");
        } else {
            result.setStatus("PROCESSING");
        }
        return result;
    }

    @Override
    public VerifiedNotification verifyNotification(String provider, Map<String, String> headers, String body) {
        String signature = headerIgnoreCase(headers, HEADER_SIGNATURE);
        if (signature == null || signature.isBlank()) {
            throw new BizException(ErrorCode.PAYMENT_SIGNATURE_INVALID);
        }
        String expected = sign(body);
        if (!constantTimeEquals(expected, signature.trim())) {
            throw new BizException(ErrorCode.PAYMENT_SIGNATURE_INVALID);
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (Exception e) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFICATION_INVALID);
        }
        String providerEventId = text(root, "eventId");
        if (providerEventId == null || providerEventId.isBlank()) {
            providerEventId = UUID.randomUUID().toString();
        }
        String eventType = text(root, "eventType");
        if (eventType == null || eventType.isBlank()) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFICATION_INVALID);
        }
        String paymentNo = text(root, "paymentNo");
        String refundNo = text(root, "refundNo");
        if (eventType.startsWith("PAYMENT_") && (paymentNo == null || paymentNo.isBlank())) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFICATION_INVALID);
        }
        if (eventType.startsWith("REFUND_") && (refundNo == null || refundNo.isBlank())) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFICATION_INVALID);
        }
        VerifiedNotification notification = new VerifiedNotification();
        notification.setProvider(provider);
        notification.setProviderEventId(providerEventId);
        notification.setEventType(eventType);
        notification.setPaymentNo(paymentNo);
        notification.setRefundNo(refundNo);
        notification.setProviderPaymentId(text(root, "providerPaymentId"));
        notification.setProviderRefundId(text(root, "providerRefundId"));
        if (root.hasNonNull("amount")) {
            notification.setAmount(new BigDecimal(root.get("amount").asText()));
        }
        notification.setCurrency(text(root, "currency"));
        String occurred = text(root, "occurredAt");
        if (occurred != null && !occurred.isBlank()) {
            try {
                notification.setOccurredTime(LocalDateTime.parse(occurred.replace("Z", "")));
            } catch (Exception e) {
                notification.setOccurredTime(LocalDateTime.now(ZoneOffset.UTC));
            }
        } else {
            notification.setOccurredTime(LocalDateTime.now(ZoneOffset.UTC));
        }
        notification.setRawPayload(body);
        return notification;
    }

    public String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Mock 支付通知签名失败", e);
        }
    }

    private String headerIgnoreCase(Map<String, String> headers, String name) {
        if (headers == null) {
            return null;
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean constantTimeEquals(String expected, String actual) {
        byte[] left = expected.getBytes(StandardCharsets.UTF_8);
        byte[] right = actual.getBytes(StandardCharsets.UTF_8);
        if (left.length != right.length) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < left.length; i++) {
            diff |= left[i] ^ right[i];
        }
        return diff == 0;
    }

    private String text(JsonNode root, String field) {
        return root.hasNonNull(field) ? root.get(field).asText() : null;
    }
}
