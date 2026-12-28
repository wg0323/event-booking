package com.evenro.eventbooking.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onFilterClick: () -> Unit,
    onEventClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        query = query,
        filter = filter,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        onClearFilters = viewModel::clearFilters,
        onFilterClick = onFilterClick,
        onBack = onBack,
        onEventClick = onEventClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
    )
}
