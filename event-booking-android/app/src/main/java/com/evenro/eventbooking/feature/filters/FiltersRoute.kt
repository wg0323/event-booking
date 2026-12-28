package com.evenro.eventbooking.feature.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun FiltersRoute(
    onBack: () -> Unit,
    onApplied: (total: Int?) -> Unit,
    viewModel: FiltersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is FiltersEvent.Applied) {
                onApplied(event.total)
            }
        }
    }
    FiltersScreen(
        state = state,
        onToggleCategory = viewModel::toggleCategory,
        onSelectTimeOption = viewModel::selectTimeOption,
        onStartDateChange = viewModel::onStartDateChange,
        onEndDateChange = viewModel::onEndDateChange,
        onSelectCity = viewModel::selectCity,
        onMinPriceChange = viewModel::onMinPriceChange,
        onMaxPriceChange = viewModel::onMaxPriceChange,
        onTogglePricePreset = viewModel::togglePricePreset,
        onReset = viewModel::reset,
        onApply = viewModel::apply,
        onBack = onBack,
    )
}
