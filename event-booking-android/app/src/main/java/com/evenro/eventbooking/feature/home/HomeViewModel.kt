package com.evenro.eventbooking.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.EventQueryBuilder
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.NotificationRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.model.EventSummary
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

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val message: UiText) : HomeUiState
    data class Content(
        val user: UserProfile?,
        val isLoggedIn: Boolean,
        val unreadCount: Int,
        val selectedCategory: String?,
        val events: List<EventSummary>,
        val total: Int,
        val subscribedIds: Set<String>,
        val isRefreshing: Boolean,
    ) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val notificationRepository: NotificationRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    private val selectedCategory = MutableStateFlow<String?>(null)
    private var loadJob: Job? = null

    init {
        loadHome(showLoading = true)
    }

    fun retry() {
        loadHome(showLoading = true)
    }

    fun refresh() {
        val current = _uiState.value
        if (current is HomeUiState.Content) {
            if (current.isRefreshing) return
            _uiState.value = current.copy(isRefreshing = true)
            loadHome(showLoading = false)
        } else {
            loadHome(showLoading = true)
        }
    }

    fun onCategorySelected(categoryCode: String?) {
        val normalized = categoryCode?.let { EventCategory.fromCode(it)?.code }
        if (selectedCategory.value == normalized) return
        selectedCategory.value = normalized
        loadHome(showLoading = true)
    }

    fun toggleSubscribe(eventId: String) {
        val content = _uiState.value as? HomeUiState.Content ?: return
        if (!content.isLoggedIn) return
        val wasSubscribed = eventId in content.subscribedIds
        val optimistic = if (wasSubscribed) content.subscribedIds - eventId else content.subscribedIds + eventId
        _uiState.value = content.copy(subscribedIds = optimistic)
        viewModelScope.launch(ioDispatcher) {
            val result: Result<Unit> = if (wasSubscribed) {
                subscriptionRepository.unsubscribe(TargetType.EVENT, eventId)
            } else {
                subscriptionRepository.subscribe(TargetType.EVENT, eventId).map { Unit }
            }
            if (result.isSuccess) {
                _messages.emit(
                    UiText.Res(
                        if (wasSubscribed) R.string.detail_unsubscribe_success else R.string.detail_subscribe_success,
                    ),
                )
            } else {
                val current = _uiState.value
                if (current is HomeUiState.Content) {
                    val reverted = if (wasSubscribed) current.subscribedIds + eventId else current.subscribedIds - eventId
                    _uiState.value = current.copy(subscribedIds = reverted)
                }
                val error = result.exceptionOrNull() ?: IllegalStateException("toggle subscribe failed")
                _messages.emit(ErrorMapper.toUiText(error))
            }
        }
    }

    private fun loadHome(showLoading: Boolean) {
        loadJob?.cancel()
        if (showLoading) {
            _uiState.value = HomeUiState.Loading
        }
        loadJob = viewModelScope.launch(ioDispatcher) {
            val session = sessionSource.session.first()
            val user = session.user
            val category = selectedCategory.value
            val filter = EventFilter(
                categories = category?.let { setOf(it) } ?: emptySet(),
                cityCode = user?.cityCode,
            )
            val query = EventQueryBuilder.build(
                filter = filter,
                scope = EventQueryBuilder.SCOPE_UPCOMING,
                limit = HOME_PAGE_SIZE,
            )
            val eventsResult = catalogRepository.events(query)
            val page = eventsResult.getOrNull()
            if (page == null) {
                val error = eventsResult.exceptionOrNull() ?: IllegalStateException("load events failed")
                val uiMessage = ErrorMapper.toUiText(error)
                val current = _uiState.value
                if (showLoading || current !is HomeUiState.Content) {
                    _uiState.value = HomeUiState.Error(uiMessage)
                } else {
                    _uiState.value = current.copy(isRefreshing = false)
                    _messages.emit(uiMessage)
                }
                return@launch
            }
            val unreadCount = if (session.isLoggedIn) {
                notificationRepository.unreadCount().getOrElse { 0 }
            } else {
                0
            }
            val subscribedIds = if (session.isLoggedIn) {
                subscriptionRepository.list(TargetType.EVENT)
                    .getOrNull()
                    ?.filter { it.isActive }
                    ?.map { it.targetId }
                    ?.toSet()
                    ?: emptySet()
            } else {
                emptySet()
            }
            _uiState.value = HomeUiState.Content(
                user = user,
                isLoggedIn = session.isLoggedIn,
                unreadCount = unreadCount,
                selectedCategory = category,
                events = page.items,
                total = page.total,
                subscribedIds = subscribedIds,
                isRefreshing = false,
            )
        }
    }

    companion object {
        const val HOME_PAGE_SIZE = 12
    }
}
