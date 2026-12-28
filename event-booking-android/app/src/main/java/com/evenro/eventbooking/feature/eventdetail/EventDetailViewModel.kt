package com.evenro.eventbooking.feature.eventdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventDetail
import com.evenro.eventbooking.core.model.SubscriptionStatus
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.model.TicketType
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

data class SubscriptionUi(
    val subscribed: Boolean = false,
    val subscriptionId: String? = null,
)

sealed interface EventDetailUiState {
    data object Loading : EventDetailUiState
    data class Error(val message: UiText) : EventDetailUiState
    data class Content(
        val eventId: String,
        val detail: EventDetail,
        val heroImageUrl: String?,
        val ticketTypes: List<TicketType>,
        val isLoggedIn: Boolean,
        val subscription: SubscriptionUi,
        val isTogglingSubscription: Boolean = false,
    ) : EventDetailUiState
}

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    val eventId: String = savedStateHandle.get<String>(ARG_EVENT_ID).orEmpty()

    private val _uiState = MutableStateFlow<EventDetailUiState>(EventDetailUiState.Loading)
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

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

    fun toggleSubscription() {
        val content = _uiState.value as? EventDetailUiState.Content ?: return
        val summary = content.detail.summary
        if (summary.isCancelled) {
            val message = UiText.Res(R.string.detail_cancelled_sub_tip)
            viewModelScope.launch(ioDispatcher) { _messages.emit(message) }
            return
        }
        if (summary.isPast) {
            val message = UiText.Res(R.string.detail_ended_banner)
            viewModelScope.launch(ioDispatcher) { _messages.emit(message) }
            return
        }
        if (!content.isLoggedIn) {
            _requireLogin.tryEmit(eventId)
            return
        }
        if (content.isTogglingSubscription) return
        val wasSubscribed = content.subscription.subscribed
        _uiState.value = content.copy(isTogglingSubscription = true)
        viewModelScope.launch(ioDispatcher) {
            val latest = _uiState.value as? EventDetailUiState.Content ?: return@launch
            val result: Result<SubscriptionStatus?> = if (wasSubscribed) {
                subscriptionRepository.unsubscribe(TargetType.EVENT, eventId).map { null }
            } else {
                subscriptionRepository.subscribe(TargetType.EVENT, eventId).map { subscription ->
                    SubscriptionStatus(
                        subscribed = true,
                        subscriptionId = subscription.id,
                        rules = subscription.rules,
                    )
                }
            }
            if (result.isSuccess) {
                val updated = result.getOrNull()
                _uiState.value = latest.copy(
                    isTogglingSubscription = false,
                    subscription = if (wasSubscribed) {
                        SubscriptionUi(subscribed = false)
                    } else {
                        SubscriptionUi(subscribed = true, subscriptionId = updated?.subscriptionId)
                    },
                )
                _messages.emit(
                    UiText.Res(
                        if (wasSubscribed) R.string.detail_unsubscribe_success else R.string.detail_subscribe_success,
                    ),
                )
            } else {
                _uiState.value = latest.copy(isTogglingSubscription = false)
                val error = result.exceptionOrNull() ?: IllegalStateException("toggle subscription failed")
                _messages.emit(ErrorMapper.toUiText(error))
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.value = EventDetailUiState.Loading
        loadJob = viewModelScope.launch(ioDispatcher) {
            val detailResult = catalogRepository.eventDetail(eventId)
            val detail = detailResult.getOrNull()
            if (detail == null) {
                val error = detailResult.exceptionOrNull() ?: IllegalStateException("load event failed")
                _uiState.value = EventDetailUiState.Error(ErrorMapper.toUiText(error))
                return@launch
            }
            val ticketTypes = if (detail.ticketTypes.isEmpty() && detail.summary.priceAvailable) {
                catalogRepository.ticketTypes(eventId).getOrElse { emptyList() }
            } else {
                detail.ticketTypes
            }
            val session = sessionSource.session.first()
            val canSubscribe = session.isLoggedIn && !detail.summary.isPast
            val subscription = if (canSubscribe) {
                val status = subscriptionRepository.status(TargetType.EVENT, eventId).getOrNull()
                SubscriptionUi(subscribed = status?.subscribed == true, subscriptionId = status?.subscriptionId)
            } else {
                SubscriptionUi()
            }
            _uiState.value = EventDetailUiState.Content(
                eventId = eventId,
                detail = detail,
                heroImageUrl = detail.summary.coverUrl?.takeIf { it.isNotBlank() } ?: detail.galleryUrls.firstOrNull(),
                ticketTypes = ticketTypes,
                isLoggedIn = session.isLoggedIn,
                subscription = subscription,
            )
        }
    }

    companion object {
        const val ARG_EVENT_ID = "eventId"
    }
}
