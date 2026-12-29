package com.eventbooking.payment.gateway;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mock 渠道内部状态（仅开发/测试使用）：模拟支付结果、退款行为与查询次数。
 */
@Component
public class MockControlService {

    public static final String REFUND_MODE_SUCCEED = "SUCCEED";
    public static final String REFUND_MODE_ALWAYS_FAIL = "ALWAYS_FAIL";
    public static final String REFUND_MODE_SLOW_SUCCESS = "SLOW_SUCCESS";

    private final Map<String, String> payStates = new ConcurrentHashMap<>();
    private final Map<Long, String> refundModes = new ConcurrentHashMap<>();
    private final Map<String, String> refundStates = new ConcurrentHashMap<>();
    private final Map<String, String> refundModesByNo = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> refundQueryCounts = new ConcurrentHashMap<>();

    public void setPayState(String paymentNo, String state) {
        payStates.put(paymentNo, state);
    }

    public String getPayState(String paymentNo) {
        return payStates.getOrDefault(paymentNo, "PROCESSING");
    }

    public void setRefundMode(Long orderId, String mode) {
        if (orderId == null) {
            return;
        }
        refundModes.put(orderId, mode == null ? REFUND_MODE_SUCCEED : mode);
    }

    public String getRefundMode(Long orderId) {
        return refundModes.getOrDefault(orderId, REFUND_MODE_SUCCEED);
    }

    public void putRefundState(String refundNo, String mode, String state) {
        refundModesByNo.put(refundNo, mode);
        refundStates.put(refundNo, state);
    }

    public String getRefundState(String refundNo) {
        return refundStates.getOrDefault(refundNo, "PROCESSING");
    }

    public String getRefundModeByNo(String refundNo) {
        return refundModesByNo.getOrDefault(refundNo, REFUND_MODE_SUCCEED);
    }

    public int incrementRefundQueryCount(String refundNo) {
        return refundQueryCounts.computeIfAbsent(refundNo, key -> new AtomicInteger()).incrementAndGet();
    }

    public void reset() {
        payStates.clear();
        refundModes.clear();
        refundStates.clear();
        refundModesByNo.clear();
        refundQueryCounts.clear();
    }
}
