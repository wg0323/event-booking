package com.evenro.eventbooking.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.EventQueryBuilder
import com.evenro.eventbooking.core.common.PagingMerge
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchUiState {
    data class Loading(val query: String) : SearchUiState
    data class Error(val query: String, val message: UiText) : SearchUiState
    data class Empty(val query: String, val filter: EventFilter) : SearchUiState
    data class Content(
        val query: String,
        val filter: EventFilter,
        val items: List<EventSummary>,
        val total: Int,
        val nextCursor: String?,
        val hasMore: Boolean,
        val isLoadingMore: Boolean,
        val loadMoreFailed: Boolean,
    ) : SearchUiState
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val filterStore: CatalogFilterStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    /** 搜索框实时文本（来自共享筛选条件）。 */
    val query: StateFlow<String> = filterStore.filter
        .map { it.query }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), filterStore.filter.value.query)

    /** 当前生效的筛选条件（关键词 + 分类/时间/城市/价格）。 */
    val filter: StateFlow<EventFilter> = filterStore.filter
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), filterStore.filter.value)

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Loading(filterStore.filter.value.query))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val retryTick = MutableStateFlow(0)

    init {
        viewModelScope.launch(ioDispatcher) {
            combine(filterStore.filter, retryTick) { currentFilter, _ -> currentFilter }
                .collectLatest { currentFilter ->
                    _uiState.value = SearchUiState.Loading(currentFilter.query)
                    if (currentFilter.query.isNotBlank()) {
                        delay(DEBOUNCE_MS)
                    }
                    search(currentFilter)
                }
        }
    }

    fun onQueryChange(value: String) {
        filterStore.updateQuery(value)
    }

    fun clearQuery() {
        filterStore.updateQuery("")
    }

    /** 无结果空态“清除筛选”：保留关键词，清除分类/时间/城市/价格条件。 */
    fun clearFilters() {
        val current = filterStore.filter.value
        filterStore.apply(EventFilter(query = current.query))
    }

    fun retry() {
        retryTick.update { it + 1 }
    }

    fun loadMore() {
        val current = _uiState.value as? SearchUiState.Content ?: return
        if (!current.hasMore || current.isLoadingMore) return
        _uiState.value = current.copy(isLoadingMore = true, loadMoreFailed = false)
        viewModelScope.launch(ioDispatcher) {
            val query = EventQueryBuilder.build(
                filter = current.filter,
                scope = EventQueryBuilder.SCOPE_UPCOMING,
                cursor = current.nextCursor,
                limit = PAGE_SIZE,
            )
            val result = catalogRepository.events(query)
            val page = result.getOrNull()
            val latest = _uiState.value as? SearchUiState.Content ?: return@launch
            if (latest.query != current.query || latest.filter != current.filter) return@launch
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

    private suspend fun search(currentFilter: EventFilter) {
        val query = EventQueryBuilder.build(
            filter = currentFilter,
            scope = EventQueryBuilder.SCOPE_UPCOMING,
            limit = PAGE_SIZE,
        )
        val result = catalogRepository.events(query)
        val page = result.getOrNull()
        if (page == null) {
            val error = result.exceptionOrNull() ?: IllegalStateException("search failed")
            _uiState.value = SearchUiState.Error(currentFilter.query, ErrorMapper.toUiText(error))
            return
        }
        _uiState.value = if (page.items.isEmpty()) {
            SearchUiState.Empty(currentFilter.query, currentFilter)
        } else {
            SearchUiState.Content(
                query = currentFilter.query,
                filter = currentFilter,
                items = page.items,
                total = page.total,
                nextCursor = page.nextCursor,
                hasMore = page.hasMore,
                isLoadingMore = false,
                loadMoreFailed = false,
            )
        }
    }

    companion object {
        const val DEBOUNCE_MS = 350L
        const val PAGE_SIZE = 20
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
