package com.evenro.eventbooking.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.EventQueryBuilder
import com.evenro.eventbooking.core.common.PagingMerge
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.TargetType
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EventsScope(val apiValue: String) {
    UPCOMING(EventQueryBuilder.SCOPE_UPCOMING),
    PAST(EventQueryBuilder.SCOPE_PAST),
}

sealed interface EventsUiState {
    data object Loading : EventsUiState
    data class Error(val message: UiText) : EventsUiState
    data class Content(
        val scope: EventsScope,
        val items: List<EventSummary>,
        val total: Int,
        val nextCursor: String?,
        val hasMore: Boolean,
        val isLoadingMore: Boolean,
        val loadMoreFailed: Boolean,
        val subscribedIds: Set<String>,
        val isLoggedIn: Boolean,
    ) : EventsUiState
}

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val sessionSource: SessionSource,
    private val filterStore: CatalogFilterStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<EventsUiState>(EventsUiState.Loading)
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    private val scope = MutableStateFlow(EventsScope.UPCOMING)
    private val retryTick = MutableStateFlow(0)

    init {
        viewModelScope.launch(ioDispatcher) {
            combine(scope, filterStore.filter, retryTick) { currentScope, filter, _ -> currentScope to filter }
                .collectLatest { (currentScope, filter) ->
                    loadFirstPage(currentScope, filter)
                }
        }
    }

    fun selectScope(newScope: EventsScope) {
        if (scope.value == newScope) return
        scope.value = newScope
    }

    fun retry() {
        retryTick.update { it + 1 }
    }

    fun loadMore() {
        val current = _uiState.value as? EventsUiState.Content ?: return
        if (!current.hasMore || current.isLoadingMore) return
        _uiState.value = current.copy(isLoadingMore = true, loadMoreFailed = false)
        viewModelScope.launch(ioDispatcher) {
            val query = EventQueryBuilder.build(
                filter = filterForEvents(filterStore.filter.value),
                scope = current.scope.apiValue,
                cursor = current.nextCursor,
                limit = PAGE_SIZE,
            )
            val result = catalogRepository.events(query)
            val page = result.getOrNull()
            val latest = _uiState.value as? EventsUiState.Content ?: return@launch
            if (latest.scope != current.scope) return@launch
            if (page == null) {
                _uiState.value = latest.copy(isLoadingMore = false, loadMoreFailed = true)
            } else {
                _uiState.value = latest.copy(
                    items = PagingMerge.mergeById(latest.items, page.items) { it.id },
                    total = page.total,
                    nextCursor = page.nextCursor,
                    hasMore = page.hasMore,
                    isLoadingMore = false,
                    loadMoreFailed = false,
                )
            }
        }
    }

    fun toggleSubscribe(eventId: String) {
        val content = _uiState.value as? EventsUiState.Content ?: return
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
                    UiText.Res(if (wasSubscribed) R.string.detail_unsubscribe_success else R.string.detail_subscribe_success),
                )
            } else {
                val latest = _uiState.value
                if (latest is EventsUiState.Content) {
                    val reverted = if (wasSubscribed) latest.subscribedIds + eventId else latest.subscribedIds - eventId
                    _uiState.value = latest.copy(subscribedIds = reverted)
                }
                val error = result.exceptionOrNull() ?: IllegalStateException("toggle subscribe failed")
                _messages.emit(ErrorMapper.toUiText(error))
            }
        }
    }

    private suspend fun loadFirstPage(currentScope: EventsScope, filter: com.evenro.eventbooking.core.common.EventFilter) {
        _uiState.value = EventsUiState.Loading
        val session = sessionSource.session.first()
        val query = EventQueryBuilder.build(
            filter = filterForEvents(filter),
            scope = currentScope.apiValue,
            limit = PAGE_SIZE,
        )
        val result = catalogRepository.events(query)
        val page = result.getOrNull()
        if (page == null) {
            val error = result.exceptionOrNull() ?: IllegalStateException("load events failed")
            _uiState.value = EventsUiState.Error(ErrorMapper.toUiText(error))
            return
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
        _uiState.value = EventsUiState.Content(
            scope = currentScope,
            items = page.items,
            total = page.total,
            nextCursor = page.nextCursor,
            hasMore = page.hasMore,
            isLoadingMore = false,
            loadMoreFailed = false,
            subscribedIds = subscribedIds,
            isLoggedIn = session.isLoggedIn,
        )
    }

    /** 活动列表不携带搜索关键词，仅应用分类/时间/城市/价格筛选。 */
    private fun filterForEvents(filter: com.evenro.eventbooking.core.common.EventFilter) = filter.copy(query = "")

    companion object {
        const val PAGE_SIZE = 10
    }
}
