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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SignUpUiState(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val agreed: Boolean = true,
    val nameError: UiText? = null,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val confirmError: UiText? = null,
    val agreeError: UiText? = null,
    val submit: SubmitState = SubmitState.Idle,
)

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthNavEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthNavEvent> = _events.asSharedFlow()

    fun onDisplayNameChange(value: String) {
        _uiState.update {
            it.copy(displayName = value, nameError = null, submit = it.submit.resetIfError())
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(email = value, emailError = null, submit = it.submit.resetIfError())
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(password = value, passwordError = null, submit = it.submit.resetIfError())
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(confirmPassword = value, confirmError = null, submit = it.submit.resetIfError())
        }
    }

    fun onAgreedChange(value: Boolean) {
        _uiState.update {
            it.copy(agreed = value, agreeError = null, submit = it.submit.resetIfError())
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.submit is SubmitState.Loading) return
        val nameError = if (!Validators.isDisplayNameValid(state.displayName)) {
            UiText.Res(R.string.err_name_required)
        } else {
            null
        }
        val emailError = if (!Validators.isEmailValid(state.email)) {
            UiText.Res(R.string.err_email_invalid)
        } else {
            null
        }
        val passwordError = if (!Validators.isPasswordStrong(state.password)) {
            UiText.Res(R.string.err_password_weak)
        } else {
            null
        }
        val confirmError = if (!Validators.doPasswordsMatch(state.password, state.confirmPassword)) {
            UiText.Res(R.string.err_confirm_mismatch)
        } else {
            null
        }
        val agreeError = if (!state.agreed) UiText.Res(R.string.err_agree_required) else null
        if (nameError != null || emailError != null || passwordError != null || confirmError != null || agreeError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmError = confirmError,
                    agreeError = agreeError,
                )
            }
            return
        }
        _uiState.update { it.copy(submit = SubmitState.Loading) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.register(
                displayName = state.displayName,
                email = state.email,
                password = state.password,
                confirmPassword = state.confirmPassword,
            )
            val registered = result.getOrNull()
            if (registered != null) {
                _uiState.update { it.copy(submit = SubmitState.Idle) }
                _events.emit(
                    AuthNavEvent.ToVerifyEmail(
                        email = registered.email,
                        resendAfterSeconds = registered.resendAfterSeconds,
                    ),
                )
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("register failed")
                _uiState.update { it.copy(submit = SubmitState.Error(ErrorMapper.toUiText(error))) }
            }
        }
    }
}
