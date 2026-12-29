package com.eventbooking.payment.gateway;

/**
 * 统一支付状态（适配器内渠道状态归一）。
 */
public enum GatewayPaymentState {
    SUCCESS,
    FAIL,
    PROCESSING,
    CLOSED,
    NOT_FOUND
}
