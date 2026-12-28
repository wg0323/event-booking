package com.evenro.eventbooking.feature.filters

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.EventQueryBuilder
import com.evenro.eventbooking.core.common.TimeFilterOption
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.model.EventCategory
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

data class PricePreset(
    @StringRes val labelRes: Int,
    val minPrice: String?,
    val maxPrice: String?,
)

val pricePresets: List<PricePreset> = listOf(
    PricePreset(R.string.filter_price_free, "0", "0"),
    PricePreset(R.string.filter_price_under_100, "0", "100"),
    PricePreset(R.string.filter_price_100_300, "100", "300"),
    PricePreset(R.string.filter_price_above_300, "300", null),
)

data class FiltersUiState(
    val draft: EventFilter = EventFilter(),
    val isCounting: Boolean = false,
    val error: UiText? = null,
)

sealed interface FiltersEvent {
    data class Applied(val total: Int?) : FiltersEvent
}

@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val filterStore: CatalogFilterStore,
    private val catalogRepository: CatalogRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiltersUiState(draft = filterStore.filter.value))
    val uiState: StateFlow<FiltersUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FiltersEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<FiltersEvent> = _events.asSharedFlow()

    private fun updateDraft(transform: (EventFilter) -> EventFilter) {
        if (_uiState.value.isCounting) return
        _uiState.update { state ->
            state.copy(draft = transform(state.draft).normalized(), error = null)
        }
    }

    fun toggleCategory(categoryCode: String) {
        val normalized = EventCategory.fromCode(categoryCode)?.code ?: return
        updateDraft { filter ->
            val next = if (normalized in filter.categories) {
                filter.categories - normalized
            } else {
                filter.categories + normalized
            }
            filter.copy(categories = next)
        }
    }

    fun selectTimeOption(option: TimeFilterOption) {
        updateDraft { it.copy(timeOption = option) }
    }

    fun onStartDateChange(value: String) {
        updateDraft { it.copy(timeOption = TimeFilterOption.CUSTOM, customStartDate = value) }
    }

    fun onEndDateChange(value: String) {
        updateDraft { it.copy(timeOption = TimeFilterOption.CUSTOM, customEndDate = value) }
    }

    fun selectCity(cityCode: String?) {
        updateDraft { it.copy(cityCode = cityCode) }
    }

    fun onMinPriceChange(value: String) {
        updateDraft { it.copy(minPrice = sanitizePriceInput(value)) }
    }

    fun onMaxPriceChange(value: String) {
        updateDraft { it.copy(maxPrice = sanitizePriceInput(value)) }
    }

    fun togglePricePreset(preset: PricePreset) {
        updateDraft { filter ->
            if (filter.minPrice == preset.minPrice && filter.maxPrice == preset.maxPrice) {
                filter.copy(minPrice = null, maxPrice = null)
            } else {
                filter.copy(minPrice = preset.minPrice, maxPrice = preset.maxPrice)
            }
        }
    }

    fun reset() {
        updateDraft { filter -> EventFilter(query = filter.query) }
    }

    fun apply() {
        val state = _uiState.value
        if (state.isCounting) return
        val draft = state.draft.normalized()
        if (draft.timeOption == TimeFilterOption.CUSTOM && !EventQueryBuilder.isCustomRangeValid(draft)) {
            _uiState.value = state.copy(error = UiText.Res(R.string.filter_invalid_date))
            return
        }
        if (!EventQueryBuilder.isPriceRangeValid(draft.minPrice, draft.maxPrice)) {
            _uiState.value = state.copy(error = UiText.Res(R.string.filter_invalid_price))
            return
        }
        _uiState.value = state.copy(draft = draft, isCounting = true, error = null)
        viewModelScope.launch(ioDispatcher) {
            // 应用前统计结果数量（失败不阻塞应用，搜索页会重新查询并展示真实数量）
            val countQuery = EventQueryBuilder.build(
                filter = draft.copy(query = ""),
                scope = EventQueryBuilder.SCOPE_UPCOMING,
                limit = 1,
            )
            val total = catalogRepository.events(countQuery).getOrNull()?.total
            filterStore.apply(draft)
            _uiState.value = _uiState.value.copy(isCounting = false)
            _events.emit(FiltersEvent.Applied(total))
        }
    }

    private fun sanitizePriceInput(raw: String): String {
        val builder = StringBuilder()
        var dotSeen = false
        raw.forEach { ch ->
            when {
                ch.isDigit() -> builder.append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    builder.append(ch)
                }
            }
        }
        return builder.toString().take(MAX_PRICE_LENGTH)
    }

    companion object {
        private const val MAX_PRICE_LENGTH = 8
    }
}
