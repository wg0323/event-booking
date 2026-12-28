package com.evenro.eventbooking.core.network

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorMapperTest {
    @Test
    fun `network and timeout errors map to friendly resources`() {
        assertEquals(UiText.Res(R.string.error_network), ErrorMapper.toUiText(ApiException(ErrorCodes.NETWORK)))
        assertEquals(UiText.Res(R.string.error_timeout), ErrorMapper.toUiText(ApiException(ErrorCodes.TIMEOUT)))
        assertEquals(UiText.Res(R.string.error_unknown), ErrorMapper.toUiText(IllegalStateException("boom")))
    }

    @Test
    fun `contract auth codes map to specific messages`() {
        assertEquals(UiText.Res(R.string.auth_invalid_credentials), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_INVALID_CREDENTIALS)))
        assertEquals(UiText.Res(R.string.auth_email_not_verified), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_EMAIL_NOT_VERIFIED)))
        assertEquals(UiText.Res(R.string.auth_email_registered), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_EMAIL_ALREADY_REGISTERED)))
        assertEquals(UiText.Res(R.string.auth_code_expired), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_CODE_EXPIRED)))
        assertEquals(UiText.Res(R.string.auth_code_attempts), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_CODE_ATTEMPTS_EXCEEDED)))
        assertEquals(UiText.Res(R.string.auth_code_frequent), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_CODE_FREQUENT)))
        assertEquals(UiText.Res(R.string.auth_rate_limited), ErrorMapper.toUiText(ApiException(ErrorCodes.AUTH_RATE_LIMITED)))
        assertEquals(UiText.Res(R.string.auth_email_send_failed), ErrorMapper.toUiText(ApiException(ErrorCodes.EMAIL_SEND_FAILED)))
    }

    @Test
    fun `session and subscription errors map to expected messages`() {
        assertEquals(UiText.Res(R.string.error_unauthorized), ErrorMapper.toUiText(ApiException(ErrorCodes.UNAUTHORIZED, 401)))
        assertEquals(UiText.Res(R.string.error_conflict), ErrorMapper.toUiText(ApiException(ErrorCodes.SUBSCRIPTION_RULE_MANDATORY, 409)))
        assertEquals(UiText.Res(R.string.error_target_unavailable), ErrorMapper.toUiText(ApiException(ErrorCodes.SUBSCRIPTION_TARGET_UNAVAILABLE, 409)))
        assertEquals(UiText.Res(R.string.error_not_found), ErrorMapper.toUiText(ApiException(ErrorCodes.CATALOG_EVENT_NOT_FOUND, 404)))
    }

    @Test
    fun `validation error prefers server message when present`() {
        assertEquals(
            UiText.Raw("邮箱格式不正确"),
            ErrorMapper.toUiText(ApiException(ErrorCodes.VALIDATION_ERROR, 400, "邮箱格式不正确")),
        )
        assertEquals(
            UiText.Res(R.string.error_validation),
            ErrorMapper.toUiText(ApiException(ErrorCodes.VALIDATION_ERROR, 400, null)),
        )
    }
}
