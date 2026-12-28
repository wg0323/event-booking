package com.eventbooking.framework.idempotent;

/**
 * 幂等获取结果状态。
 */
public enum IdempotencyState {
    FIRST_TIME, DUPLICATE, CONFLICT, PAYLOAD_MISMATCH, RESULT_TOO_LARGE
}
