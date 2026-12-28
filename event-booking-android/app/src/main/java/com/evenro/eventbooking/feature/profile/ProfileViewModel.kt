package com.evenro.eventbooking.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.AuthRepository
import com.evenro.eventbooking.core.data.NotificationRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.model.UserProfile
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Error(val message: UiText) : ProfileUiState
    data class Content(
        val user: UserProfile?,
        val isLoggedIn: Boolean,
        val eventSubscriptionCount: Int,
        val organizerSubscriptionCount: Int,
        val unreadCount: Int,
        val isRefreshing: Boolean = false,
        val isLoggingOut: Boolean = false,
    ) : ProfileUiState
}

sealed interface ProfileEvent {
    data object LoggedOut : ProfileEvent
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val sessionSource: SessionSource,
    private val userRepository: UserRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val notificationRepository: NotificationRepository,
    private val authRepository: AuthRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ProfileEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ProfileEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() {
        load(showLoading = true)
    }

    /** 返回本页时刷新（例如编辑资料保存后回到“我的”）。首次进入由 init 加载。 */
    fun onScreenResumed() {
        if (_uiState.value is ProfileUiState.Content) {
            load(showLoading = false)
        }
    }

    fun logout() {
        val current = _uiState.value as? ProfileUiState.Content ?: return
        if (current.isLoggingOut) return
        _uiState.value = current.copy(isLoggingOut = true)
        viewModelScope.launch(ioDispatcher) {
            authRepository.logout()
            _events.emit(ProfileEvent.LoggedOut)
        }
    }

    private fun load(showLoading: Boolean) {
        loadJob?.cancel()
        if (showLoading) {
            _uiState.value = ProfileUiState.Loading
        } else {
            val current = _uiState.value as? ProfileUiState.Content
            if (current != null) {
                _uiState.value = current.copy(isRefreshing = true)
            }
        }
        loadJob = viewModelScope.launch(ioDispatcher) {
            val session = sessionSource.session.first()
            if (!session.isLoggedIn) {
                _uiState.value = ProfileUiState.Content(
                    user = null,
                    isLoggedIn = false,
                    eventSubscriptionCount = 0,
                    organizerSubscriptionCount = 0,
                    unreadCount = 0,
                )
                return@launch
            }
            val eventsResult = subscriptionRepository.list(TargetType.EVENT)
            val organizersResult = subscriptionRepository.list(TargetType.ORGANIZER)
            val events = eventsResult.getOrNull()
            val organizers = organizersResult.getOrNull()
            if (events == null || organizers == null) {
                val error = eventsResult.exceptionOrNull()
                    ?: organizersResult.exceptionOrNull()
                    ?: IllegalStateException("load profile failed")
                val current = _uiState.value
                if (showLoading || current !is ProfileUiState.Content) {
                    _uiState.value = ProfileUiState.Error(ErrorMapper.toUiText(error))
                } else {
                    _uiState.value = current.copy(isRefreshing = false)
                }
                return@launch
            }
            val profile = userRepository.me().getOrNull() ?: session.user
            val unread = notificationRepository.unreadCount().getOrElse { 0 }
            _uiState.value = ProfileUiState.Content(
                user = profile,
                isLoggedIn = true,
                eventSubscriptionCount = events.count { it.isActive },
                organizerSubscriptionCount = organizers.count { it.isActive },
                unreadCount = unread,
                isRefreshing = false,
                isLoggingOut = false,
            )
        }
    }
}
