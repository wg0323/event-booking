package com.evenro.eventbooking.feature.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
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

data class VerifyEmailUiState(
    val code: String = "",
    val countdownSeconds: Int = 60,
    val isVerifying: Boolean = false,
    val isResending: Boolean = false,
    val error: UiText? = null,
    val notice: UiText? = null,
)

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    val email: String = savedStateHandle.get<String>(ARG_EMAIL).orEmpty()
    private val initialResendAfter: Int =
        savedStateHandle.get<String>(ARG_RESEND_AFTER)?.toIntOrNull() ?: DEFAULT_RESEND_SECONDS

    private val _uiState = MutableStateFlow(VerifyEmailUiState(countdownSeconds = initialResendAfter))
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthNavEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthNavEvent> = _events.asSharedFlow()

    private var countdownJob: Job? = null

    init {
        startCountdown(initialResendAfter)
    }

    fun onCodeChange(value: String) {
        val digits = Validators.digitsOnly(value, Validators.OTP_LENGTH)
        _uiState.update { it.copy(code = digits, error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isVerifying) return
        if (!Validators.isOtpValid(state.code)) {
            _uiState.update { it.copy(error = UiText.Res(R.string.err_code_required), notice = null) }
            return
        }
        _uiState.update { it.copy(isVerifying = true, error = null, notice = null) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.verifyEmail(email, state.code)
            val user = result.getOrNull()
            if (user != null) {
                _uiState.update { it.copy(isVerifying = false) }
                _events.emit(AuthNavEvent.ToMain(user = user, pendingRoute = null))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("verify failed")
                _uiState.update {
                    it.copy(isVerifying = false, error = ErrorMapper.toUiText(error))
                }
            }
        }
    }

    fun resend() {
        val state = _uiState.value
        if (state.isResending || state.countdownSeconds > 0) return
        _uiState.update { it.copy(isResending = true, error = null, notice = null) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.resendVerification(email)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isResending = false,
                        notice = UiText.Res(R.string.auth_resend_sent),
                    )
                }
                startCountdown(DEFAULT_RESEND_SECONDS)
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("resend failed")
                _uiState.update {
                    it.copy(isResending = false, error = ErrorMapper.toUiText(error))
                }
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
        const val ARG_EMAIL = "email"
        const val ARG_RESEND_AFTER = "resendAfter"
        const val DEFAULT_RESEND_SECONDS = 60
    }
}
