package com.evenro.eventbooking.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.common.Validators
import com.evenro.eventbooking.core.data.AuthRepository
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResetPasswordUiState(
    val email: String = "",
    val code: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val emailError: UiText? = null,
    val codeError: UiText? = null,
    val passwordError: UiText? = null,
    val confirmError: UiText? = null,
    val countdownSeconds: Int = 0,
    val isSendingCode: Boolean = false,
    val notice: UiText? = null,
    val submit: SubmitState = SubmitState.Idle,
)

@HiltViewModel
class ResetPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthNavEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthNavEvent> = _events.asSharedFlow()

    private var countdownJob: Job? = null

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(email = value, emailError = null, submit = it.submit.resetIfError())
        }
    }

    fun onCodeChange(value: String) {
        _uiState.update {
            it.copy(
                code = Validators.digitsOnly(value, Validators.OTP_LENGTH),
                codeError = null,
                submit = it.submit.resetIfError(),
            )
        }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update {
            it.copy(newPassword = value, passwordError = null, submit = it.submit.resetIfError())
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(confirmPassword = value, confirmError = null, submit = it.submit.resetIfError())
        }
    }

    fun sendCode() {
        val state = _uiState.value
        if (state.isSendingCode || state.countdownSeconds > 0) return
        if (!Validators.isEmailValid(state.email)) {
            _uiState.update { it.copy(emailError = UiText.Res(R.string.err_email_invalid)) }
            return
        }
        _uiState.update { it.copy(isSendingCode = true, emailError = null, notice = null, submit = SubmitState.Idle) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.requestPasswordReset(state.email)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSendingCode = false,
                        notice = UiText.Res(R.string.auth_reset_code_sent),
                    )
                }
                startCountdown(DEFAULT_RESEND_SECONDS)
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("send code failed")
                _uiState.update {
                    it.copy(
                        isSendingCode = false,
                        submit = SubmitState.Error(ErrorMapper.toUiText(error)),
                    )
                }
            }
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.submit is SubmitState.Loading) return
        val emailError = if (!Validators.isEmailValid(state.email)) {
            UiText.Res(R.string.err_email_invalid)
        } else {
            null
        }
        val codeError = if (!Validators.isOtpValid(state.code)) {
            UiText.Res(R.string.err_code_required)
        } else {
            null
        }
        val passwordError = if (!Validators.isPasswordStrong(state.newPassword)) {
            UiText.Res(R.string.err_password_weak)
        } else {
            null
        }
        val confirmError = if (!Validators.doPasswordsMatch(state.newPassword, state.confirmPassword)) {
            UiText.Res(R.string.err_confirm_mismatch)
        } else {
            null
        }
        if (emailError != null || codeError != null || passwordError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    codeError = codeError,
                    passwordError = passwordError,
                    confirmError = confirmError,
                )
            }
            return
        }
        _uiState.update { it.copy(submit = SubmitState.Loading) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.confirmPasswordReset(state.email, state.code, state.newPassword)
            if (result.isSuccess) {
                _uiState.update { it.copy(submit = SubmitState.Idle) }
                _events.emit(AuthNavEvent.ToSignIn)
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("reset failed")
                _uiState.update { it.copy(submit = SubmitState.Error(ErrorMapper.toUiText(error))) }
            }
        }
    }

    private fun startCountdown(seconds: Int) {
        countdownJob?.cancel()
        _uiState.update { it.copy(countdownSeconds = seconds) }
        countdownJob = viewModelScope.launch(ioDispatcher) {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(countdownSeconds = remaining) }
            }
        }
    }

    companion object {
        const val DEFAULT_RESEND_SECONDS = 60
    }
}
