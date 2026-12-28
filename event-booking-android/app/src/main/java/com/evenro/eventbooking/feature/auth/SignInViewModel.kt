package com.evenro.eventbooking.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.PendingNavigationStore
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.common.Validators
import com.evenro.eventbooking.core.data.AuthRepository
import com.evenro.eventbooking.core.model.UserProfile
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

data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val submit: SubmitState = SubmitState.Idle,
)

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val pendingNavigationStore: PendingNavigationStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthNavEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthNavEvent> = _events.asSharedFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, submit = it.submit.resetIfError()) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, submit = it.submit.resetIfError()) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.submit is SubmitState.Loading) return
        val emailError = if (!Validators.isEmailValid(state.email)) {
            UiText.Res(R.string.err_email_invalid)
        } else {
            null
        }
        val passwordError = if (state.password.isEmpty()) {
            UiText.Res(R.string.err_password_required)
        } else {
            null
        }
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        _uiState.update { it.copy(submit = SubmitState.Loading) }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.login(state.email.trim(), state.password)
            val user = result.getOrNull()
            if (user != null) {
                _uiState.update { it.copy(submit = SubmitState.Idle) }
                _events.emit(AuthNavEvent.ToMain(user = user, pendingRoute = pendingNavigationStore.consume()))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("login failed")
                _uiState.update { it.copy(submit = SubmitState.Error(ErrorMapper.toUiText(error))) }
            }
        }
    }
}

/** 表单提交失败后，用户修改任一输入即清除错误态。 */
fun SubmitState.resetIfError(): SubmitState = if (this is SubmitState.Error) SubmitState.Idle else this

/** 认证流程成功后的导航事件，由 Route 消费。 */
sealed interface AuthNavEvent {
    data class ToMain(val user: UserProfile, val pendingRoute: String?) : AuthNavEvent
    data class ToVerifyEmail(val email: String, val resendAfterSeconds: Int) : AuthNavEvent
    data object ToSignIn : AuthNavEvent
}
