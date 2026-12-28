package com.evenro.eventbooking.core.network

import kotlinx.serialization.Serializable

/** 统一响应信封：{code, message, data, traceId}。 */
@Serializable
data class ApiEnvelope<T>(
    val code: String = "",
    val message: String = "",
    val data: T? = null,
    val traceId: String? = null,
) {
    val isSuccess: Boolean get() = code == ErrorCodes.OK
}

@Serializable
data class ApiErrorDto(
    val code: String = "",
    val message: String = "",
    val traceId: String? = null,
)

object ErrorCodes {
    const val OK = "OK"

    // 本地错误码
    const val NETWORK = "LOCAL_NETWORK"
    const val TIMEOUT = "LOCAL_TIMEOUT"
    const val PARSE_ERROR = "LOCAL_PARSE_ERROR"
    const val EMPTY_DATA = "LOCAL_EMPTY_DATA"
    const val UNKNOWN = "LOCAL_UNKNOWN"

    // 契约错误码
    const val VALIDATION_ERROR = "VALIDATION_ERROR"
    const val IDEMPOTENCY_BAD_REQUEST = "IDEMPOTENCY_BAD_REQUEST"
    const val IDEMPOTENCY_CONFLICT = "IDEMPOTENCY_CONFLICT"
    const val IDEMPOTENCY_PAYLOAD_MISMATCH = "IDEMPOTENCY_PAYLOAD_MISMATCH"
    const val IDEMPOTENCY_RESULT_TOO_LARGE = "IDEMPOTENCY_RESULT_TOO_LARGE"
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val FORBIDDEN = "FORBIDDEN"
    const val NOT_FOUND = "NOT_FOUND"
    const val INTERNAL_ERROR = "INTERNAL_ERROR"
    const val AUTH_SESSION_UNAVAILABLE = "AUTH_SESSION_UNAVAILABLE"
    const val REMOTE_SERVICE_ERROR = "REMOTE_SERVICE_ERROR"
    const val AUTH_INVALID_CREDENTIALS = "AUTH_INVALID_CREDENTIALS"
    const val AUTH_EMAIL_NOT_VERIFIED = "AUTH_EMAIL_NOT_VERIFIED"
    const val AUTH_EMAIL_ALREADY_REGISTERED = "AUTH_EMAIL_ALREADY_REGISTERED"
    const val AUTH_CODE_INVALID = "AUTH_CODE_INVALID"
    const val AUTH_CODE_EXPIRED = "AUTH_CODE_EXPIRED"
    const val AUTH_CODE_ATTEMPTS_EXCEEDED = "AUTH_CODE_ATTEMPTS_EXCEEDED"
    const val AUTH_CODE_FREQUENT = "AUTH_CODE_FREQUENT"
    const val AUTH_ACCOUNT_DISABLED = "AUTH_ACCOUNT_DISABLED"
    const val AUTH_INVALID_TOKEN = "AUTH_INVALID_TOKEN"
    const val AUTH_RATE_LIMITED = "AUTH_RATE_LIMITED"
    const val EMAIL_SEND_FAILED = "EMAIL_SEND_FAILED"
    const val CATALOG_EVENT_NOT_FOUND = "CATALOG_EVENT_NOT_FOUND"
    const val CATALOG_ORGANIZER_NOT_FOUND = "CATALOG_ORGANIZER_NOT_FOUND"
    const val SUBSCRIPTION_TARGET_NOT_FOUND = "SUBSCRIPTION_TARGET_NOT_FOUND"
    const val SUBSCRIPTION_TARGET_UNAVAILABLE = "SUBSCRIPTION_TARGET_UNAVAILABLE"
    const val SUBSCRIPTION_RULE_MANDATORY = "SUBSCRIPTION_RULE_MANDATORY"
    const val SUBSCRIPTION_NOT_FOUND = "SUBSCRIPTION_NOT_FOUND"
    const val NOTIFICATION_NOT_FOUND = "NOTIFICATION_NOT_FOUND"
    const val TICKET_TYPE_NOT_FOUND = "TICKET_TYPE_NOT_FOUND"
}
