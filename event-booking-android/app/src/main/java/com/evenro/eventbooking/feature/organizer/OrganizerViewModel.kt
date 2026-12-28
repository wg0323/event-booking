package com.evenro.eventbooking.feature.organizer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.EventQueryBuilder
import com.evenro.eventbooking.core.common.PagingMerge
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.Organizer
import com.evenro.eventbooking.core.model.TargetType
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

sealed interface OrganizerUiState {
    data object Loading : OrganizerUiState
    data class Error(val message: UiText) : OrganizerUiState
    data class Content(
        val organizer: Organizer,
        val subscriberCount: Int,
        val events: List<EventSummary>,
        val eventsTotal: Int,
        val eventsNextCursor: String?,
        val eventsHasMore: Boolean,
        val isLoadingMoreEvents: Boolean,
        val loadMoreEventsFailed: Boolean,
        val isLoggedIn: Boolean,
        val subscribed: Boolean,
        val subscriptionId: String?,
        val isTogglingSubscription: Boolean,
    ) : OrganizerUiState
}

@HiltViewModel
class OrganizerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    val organizerId: String = savedStateHandle.get<String>(ARG_ORGANIZER_ID).orEmpty()

    private val _uiState = MutableStateFlow<OrganizerUiState>(OrganizerUiState.Loading)
    val uiState: StateFlow<OrganizerUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    private val _requireLogin = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val requireLogin: SharedFlow<String> = _requireLogin.asSharedFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    fun subscribe() {
        val content = _uiState.value as? OrganizerUiState.Content ?: return
        if (content.isTogglingSubscription) return
        if (!content.isLoggedIn) {
            _requireLogin.tryEmit(organizerId)
            return
        }
        if (content.subscribed) return
        _uiState.value = content.copy(isTogglingSubscription = true)
        viewModelScope.launch(ioDispatcher) {
            val result = subscriptionRepository.subscribe(TargetType.ORGANIZER, organizerId)
            val latest = _uiState.value as? OrganizerUiState.Content ?: return@launch
            val subscription = result.getOrNull()
            if (subscription != null) {
                _uiState.value = latest.copy(
                    isTogglingSubscription = false,
                    subscribed = true,
                    subscriptionId = subscription.id,
                    subscriberCount = latest.subscriberCount + 1,
                )
                _messages.emit(UiText.Res(R.string.organizer_subscribe_success))
            } else {
                _uiState.value = latest.copy(isTogglingSubscription = false)
                val error = result.exceptionOrNull() ?: IllegalStateException("subscribe organizer failed")
                _messages.emit(ErrorMapper.toUiText(error))
            }
        }
    }

    fun unsubscribe() {
        val content = _uiState.value as? OrganizerUiState.Content ?: return
        if (content.isTogglingSubscription) return
        _uiState.value = content.copy(isTogglingSubscription = true)
        viewModelScope.launch(ioDispatcher) {
            val result = subscriptionRepository.unsubscribe(TargetType.ORGANIZER, organizerId)
            val latest = _uiState.value as? OrganizerUiState.Content ?: return@launch
            if (result.isSuccess) {
                _uiState.value = latest.copy(
                    isTogglingSubscription = false,
                    subscribed = false,
                    subscriptionId = null,
                    subscriberCount = (latest.subscriberCount - 1).coerceAtLeast(0),
                )
                _messages.emit(UiText.Res(R.string.organizer_unsubscribe_success))
            } else {
                _uiState.value = latest.copy(isTogglingSubscription = false)
                val error = result.exceptionOrNull() ?: IllegalStateException("unsubscribe organizer failed")
                _messages.emit(ErrorMapper.toUiText(error))
            }
        }
    }

    fun loadMoreEvents() {
        val current = _uiState.value as? OrganizerUiState.Content ?: return
        if (!current.eventsHasMore || current.isLoadingMoreEvents) return
        _uiState.value = current.copy(isLoadingMoreEvents = true, loadMoreEventsFailed = false)
        viewModelScope.launch(ioDispatcher) {
            val result = catalogRepository.organizerEvents(
                organizerId = organizerId,
                scope = EventQueryBuilder.SCOPE_UPCOMING,
                cursor = current.eventsNextCursor,
                limit = PAGE_SIZE,
            )
            val latest = _uiState.value as? OrganizerUiState.Content ?: return@launch
            val page = result.getOrNull()
            if (page == null) {
                _uiState.value = latest.copy(isLoadingMoreEvents = false, loadMoreEventsFailed = true)
            } else {
                _uiState.value = latest.copy(
                    events = PagingMerge.mergeById(latest.events, page.items) { it.id },
                    eventsTotal = page.total,
                    eventsNextCursor = page.nextCursor,
                    eventsHasMore = page.hasMore,
                    isLoadingMoreEvents = false,
                    loadMoreEventsFailed = false,
                )
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.value = OrganizerUiState.Loading
        loadJob = viewModelScope.launch(ioDispatcher) {
            val organizerResult = catalogRepository.organizer(organizerId)
            val organizer = organizerResult.getOrNull()
            if (organizer == null) {
                val error = organizerResult.exceptionOrNull() ?: IllegalStateException("load organizer failed")
                _uiState.value = OrganizerUiState.Error(ErrorMapper.toUiText(error))
                return@launch
            }
            val eventsResult = catalogRepository.organizerEvents(
                organizerId = organizerId,
                scope = EventQueryBuilder.SCOPE_UPCOMING,
                cursor = null,
                limit = PAGE_SIZE,
            )
            val page = eventsResult.getOrNull()
            if (page == null) {
                val error = eventsResult.exceptionOrNull() ?: IllegalStateException("load organizer events failed")
                _uiState.value = OrganizerUiState.Error(ErrorMapper.toUiText(error))
                return@launch
            }
            val subscriberCount = subscriptionRepository.subscriberCount(organizerId).getOrNull()?.count ?: 0
            val session = sessionSource.session.first()
            val status = if (session.isLoggedIn) {
                subscriptionRepository.status(TargetType.ORGANIZER, organizerId).getOrNull()
            } else {
                null
            }
            _uiState.value = OrganizerUiState.Content(
                organizer = organizer,
                subscriberCount = subscriberCount,
                events = page.items,
                eventsTotal = page.total,
                eventsNextCursor = page.nextCursor,
                eventsHasMore = page.hasMore,
                isLoadingMoreEvents = false,
                loadMoreEventsFailed = false,
                isLoggedIn = session.isLoggedIn,
                subscribed = status?.subscribed == true,
                subscriptionId = status?.subscriptionId,
                isTogglingSubscription = false,
            )
        }
    }

    companion object {
        const val ARG_ORGANIZER_ID = "organizerId"
        const val PAGE_SIZE = 10
    }
}
