package com.evenro.eventbooking.core.common

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** 搜索页与筛选页共享的筛选条件（跨页面返回时保留已应用条件）。 */
@Singleton
class CatalogFilterStore @Inject constructor() {
    private val _filter = MutableStateFlow(EventFilter())
    val filter: StateFlow<EventFilter> = _filter.asStateFlow()

    fun apply(filter: EventFilter) {
        _filter.value = filter.normalized()
    }

    fun clear() {
        _filter.value = EventFilter()
    }

    fun updateQuery(query: String) {
        _filter.update { it.copy(query = query) }
    }
}
