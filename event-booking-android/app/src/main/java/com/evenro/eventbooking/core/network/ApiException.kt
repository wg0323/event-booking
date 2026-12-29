package com.evenro.eventbooking.core.network

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText

/** 统一业务异常：code、HTTP 状态码（若有）与服务端原始文案。 */
class ApiException(
    val code: String,
    val httpStatus: Int? = null,
    val serverMessage: String? = null,
) : Exception(serverMessage ?: code)

/** 错误码 → 用户可读文案（资源引用，便于测试与兜底）。 */
object ErrorMapper {
    fun toUiText(error: Throwable): UiText = when (val code = (error as? ApiException)?.code) {
        null -> UiText.Res(R.string.error_unknown)
        ErrorCodes.NETWORK -> UiText.Res(R.string.error_network)
        ErrorCodes.TIMEOUT -> UiText.Res(R.string.error_timeout)
        ErrorCodes.PARSE_ERROR -> UiText.Res(R.string.error_server)
        ErrorCodes.EMPTY_DATA -> UiText.Res(R.string.error_empty_data)
        ErrorCodes.UNKNOWN -> UiText.Res(R.string.error_unknown)
        ErrorCodes.VALIDATION_ERROR, ErrorCodes.IDEMPOTENCY_BAD_REQUEST -> {
            val server = (error as? ApiException)?.serverMessage
            if (!server.isNullOrBlank()) UiText.Raw(server) else UiText.Res(R.string.error_validation)
        }
        ErrorCodes.IDEMPOTENCY_CONFLICT,
        ErrorCodes.IDEMPOTENCY_PAYLOAD_MISMATCH,
        ErrorCodes.SUBSCRIPTION_RULE_MANDATORY,
        -> UiText.Res(R.string.error_conflict)
        ErrorCodes.IDEMPOTENCY_RESULT_TOO_LARGE -> UiText.Res(R.string.error_server)
        ErrorCodes.UNAUTHORIZED, ErrorCodes.AUTH_INVALID_TOKEN, ErrorCodes.AUTH_SESSION_UNAVAILABLE -> {
            UiText.Res(R.string.error_unauthorized)
        }
        ErrorCodes.FORBIDDEN, ErrorCodes.AUTH_ACCOUNT_DISABLED -> UiText.Res(R.string.auth_account_disabled)
        ErrorCodes.NOT_FOUND,
        ErrorCodes.CATALOG_EVENT_NOT_FOUND,
        ErrorCodes.CATALOG_ORGANIZER_NOT_FOUND,
        ErrorCodes.SUBSCRIPTION_TARGET_NOT_FOUND,
        ErrorCodes.SUBSCRIPTION_NOT_FOUND,
        ErrorCodes.NOTIFICATION_NOT_FOUND,
        ErrorCodes.TICKET_TYPE_NOT_FOUND,
        -> UiText.Res(R.string.error_not_found)
        ErrorCodes.INTERNAL_ERROR, ErrorCodes.REMOTE_SERVICE_ERROR -> UiText.Res(R.string.error_server)
        ErrorCodes.AUTH_INVALID_CREDENTIALS -> UiText.Res(R.string.auth_invalid_credentials)
        ErrorCodes.AUTH_EMAIL_NOT_VERIFIED -> UiText.Res(R.string.auth_email_not_verified)
        ErrorCodes.AUTH_EMAIL_ALREADY_REGISTERED -> UiText.Res(R.string.auth_email_registered)
        ErrorCodes.AUTH_CODE_INVALID -> UiText.Res(R.string.auth_code_invalid)
        ErrorCodes.AUTH_CODE_EXPIRED -> UiText.Res(R.string.auth_code_expired)
        ErrorCodes.AUTH_CODE_ATTEMPTS_EXCEEDED -> UiText.Res(R.string.auth_code_attempts)
        ErrorCodes.AUTH_CODE_FREQUENT -> UiText.Res(R.string.auth_code_frequent)
        ErrorCodes.AUTH_RATE_LIMITED -> UiText.Res(R.string.auth_rate_limited)
        ErrorCodes.EMAIL_SEND_FAILED -> UiText.Res(R.string.auth_email_send_failed)
        ErrorCodes.SUBSCRIPTION_TARGET_UNAVAILABLE -> UiText.Res(R.string.error_target_unavailable)
        else -> when {
            code.startsWith("AUTH_") -> UiText.Res(R.string.error_unauthorized)
            code.startsWith("ORDER_") || code.startsWith("TICKETING_") ||
                code.startsWith("PAYMENT_") || code.startsWith("REFUND_") || code.startsWith("CATALOG_") -> {
                val server = (error as? ApiException)?.serverMessage
                if (!server.isNullOrBlank()) UiText.Raw(server) else UiText.Res(R.string.error_unknown)
            }
            else -> UiText.Res(R.string.error_unknown)
        }
    }
}
