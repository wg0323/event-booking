package com.evenro.eventbooking.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.PagingMerge
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.NotificationRepository
import com.evenro.eventbooking.core.model.AppNotification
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsData(
    val items: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val isRefreshing: Boolean = false,
)

sealed interface NotificationsUiState {
    data object Loading : NotificationsUiState
    data class Error(val message: UiText) : NotificationsUiState
    data class Content(val data: NotificationsData) : NotificationsUiState
}

sealed interface NotificationsEvent {
    data class Message(val message: UiText) : NotificationsEvent
    data class OpenRoute(val routePath: String?) : NotificationsEvent
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<NotificationsUiState>(NotificationsUiState.Loading)
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<NotificationsEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<NotificationsEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() {
        load(showLoading = true)
    }

    /** 回到前台 / 页面恢复时静默刷新（首次进入由 init 加载，不重复请求）。 */
    fun onScreenResumed() {
        if (_uiState.value is NotificationsUiState.Content) {
            refresh()
        }
    }

    fun refresh() {
        val current = _uiState.value
        if (current !is NotificationsUiState.Content) {
            load(showLoading = true)
            return
        }
        if (current.data.isRefreshing) return
        _uiState.value = current.copy(data = current.data.copy(isRefreshing = true))
        load(showLoading = false)
    }

    fun loadMore() {
        val current = _uiState.value as? NotificationsUiState.Content ?: return
        val data = current.data
        if (!data.hasMore || data.isLoadingMore) return
        _uiState.value = current.copy(data = data.copy(isLoadingMore = true, loadMoreFailed = false))
        viewModelScope.launch(ioDispatcher) {
            val result = notificationRepository.page(cursor = data.nextCursor, limit = PAGE_SIZE)
            val latest = _uiState.value as? NotificationsUiState.Content ?: return@launch
            val page = result.getOrNull()
            if (page == null) {
                _uiState.value = latest.copy(data = latest.data.copy(isLoadingMore = false, loadMoreFailed = true))
            } else {
                _uiState.value = latest.copy(
                    data = latest.data.copy(
                        items = PagingMerge.mergeNotifications(latest.data.items, page.items) { it.id },
                        unreadCount = page.unreadCount,
                        nextCursor = page.nextCursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                        loadMoreFailed = false,
                    ),
                )
            }
        }
    }

    fun onNotificationClick(notification: AppNotification) {
        val current = _uiState.value as? NotificationsUiState.Content
        if (current != null && !notification.read) {
            _uiState.value = current.copy(
                data = current.data.copy(
                    items = current.data.items.map { item ->
                        if (item.id == notification.id) item.copy(read = true) else item
                    },
                    unreadCount = (current.data.unreadCount - 1).coerceAtLeast(0),
                ),
            )
            viewModelScope.launch(ioDispatcher) {
                val result = notificationRepository.markRead(notification.id)
                if (result.isFailure) {
                    val latest = _uiState.value as? NotificationsUiState.Content ?: return@launch
                    _uiState.value = latest.copy(
                        data = latest.data.copy(
                            items = latest.data.items.map { item ->
                                if (item.id == notification.id) item.copy(read = false) else item
                            },
                            unreadCount = latest.data.unreadCount + 1,
                        ),
                    )
                    _events.emit(NotificationsEvent.Message(UiText.Res(R.string.notif_mark_read_failed)))
                }
            }
        }
        _events.tryEmit(NotificationsEvent.OpenRoute(notification.routePath))
    }

    fun markAllRead() {
        val current = _uiState.value as? NotificationsUiState.Content ?: return
        if (current.data.unreadCount == 0 && current.data.items.none { !it.read }) return
        viewModelScope.launch(ioDispatcher) {
            val result = notificationRepository.markAllRead()
            if (result.isSuccess) {
                val latest = _uiState.value as? NotificationsUiState.Content ?: return@launch
                _uiState.value = latest.copy(
                    data = latest.data.copy(
                        items = latest.data.items.map { it.copy(read = true) },
                        unreadCount = 0,
                    ),
                )
                _events.emit(NotificationsEvent.Message(UiText.Res(R.string.notif_mark_all_success)))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("mark all read failed")
                _events.emit(NotificationsEvent.Message(ErrorMapper.toUiText(error)))
            }
        }
    }

    private fun load(showLoading: Boolean) {
        loadJob?.cancel()
        if (showLoading) {
            _uiState.value = NotificationsUiState.Loading
        }
        loadJob = viewModelScope.launch(ioDispatcher) {
            val result = notificationRepository.page(cursor = null, limit = PAGE_SIZE)
            val page = result.getOrNull()
            if (page == null) {
                val error = result.exceptionOrNull() ?: IllegalStateException("load notifications failed")
                val current = _uiState.value
                if (showLoading || current !is NotificationsUiState.Content) {
                    _uiState.value = NotificationsUiState.Error(ErrorMapper.toUiText(error))
                } else {
                    _uiState.value = current.copy(data = current.data.copy(isRefreshing = false))
                }
                return@launch
            }
            _uiState.value = NotificationsUiState.Content(
                NotificationsData(
                    items = page.items,
                    unreadCount = page.unreadCount,
                    nextCursor = page.nextCursor,
                    hasMore = page.hasMore,
                ),
            )
        }
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}
