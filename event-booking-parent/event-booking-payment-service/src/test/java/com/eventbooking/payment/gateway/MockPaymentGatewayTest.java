package com.eventbooking.payment.gateway;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockPaymentGatewayTest {

    private MockPaymentGateway gateway(MockControlService control) {
        return new MockPaymentGateway(control, new ObjectMapper(), "mock-secret", "jwt-secret");
    }

    @Test
    void should_verify_signed_notification_and_reject_tampered_body() {
        MockControlService control = new MockControlService();
        MockPaymentGateway gateway = gateway(control);
        String body = "{\"eventId\":\"e1\",\"eventType\":\"PAYMENT_SUCCESS\",\"paymentNo\":\"PAY1\","
                + "\"amount\":\"299.00\",\"currency\":\"CNY\",\"occurredAt\":\"2026-12-29T00:00:00Z\"}";
        Map<String, String> headers = new HashMap<>();
        headers.put("x-mock-signature", gateway.sign(body));
        VerifiedNotification notification = gateway.verifyNotification("WECHAT", headers, body);
        assertEquals("PAY1", notification.getPaymentNo());
        assertEquals("PAYMENT_SUCCESS", notification.getEventType());
        assertEquals(new BigDecimal("299.00"), notification.getAmount());

        BizException tampered = assertThrows(BizException.class,
                () -> gateway.verifyNotification("WECHAT", headers, body.replace("299.00", "1.00")));
        assertEquals(ErrorCode.PAYMENT_SIGNATURE_INVALID.getCode(), tampered.getCode());
        BizException missing = assertThrows(BizException.class,
                () -> gateway.verifyNotification("WECHAT", Map.of(), body));
        assertEquals(ErrorCode.PAYMENT_SIGNATURE_INVALID.getCode(), missing.getCode());
    }

    @Test
    void should_follow_mock_refund_behavior_modes() {
        MockControlService control = new MockControlService();
        MockPaymentGateway gateway = gateway(control);
        PaymentTransactionView payment = new PaymentTransactionView();
        payment.setPaymentNo("PAY1");
        payment.setOrderId(88L);
        payment.setProvider("WECHAT");

        control.setRefundMode(88L, MockControlService.REFUND_MODE_ALWAYS_FAIL);
        GatewayRefundResult failed = gateway.refund(payment, new BigDecimal("10.00"), "RF1", "OPS");
        assertEquals("FAILED", failed.getStatus());

        control.setRefundMode(88L, MockControlService.REFUND_MODE_SLOW_SUCCESS);
        GatewayRefundResult processing = gateway.refund(payment, new BigDecimal("10.00"), "RF2", "OPS");
        assertEquals("PROCESSING", processing.getStatus());
        GatewayRefundResult afterQuery = gateway.queryRefund(payment, "RF2");
        assertEquals("SUCCEEDED", afterQuery.getStatus());

        control.setRefundMode(88L, MockControlService.REFUND_MODE_SUCCEED);
        GatewayRefundResult succeeded = gateway.refund(payment, new BigDecimal("10.00"), "RF3", "OPS");
        assertEquals("SUCCEEDED", succeeded.getStatus());
        assertTrue(succeeded.getProviderRefundId().startsWith("MOCKRF_"));
    }
}
