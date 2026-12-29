package com.evenro.eventbooking.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun OrdersRoute(
    onBack: () -> Unit,
    onOpenOrder: (String) -> Unit,
    viewModel: OrdersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { }
    OrdersScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectTab = viewModel::selectTab,
        onOpenOrder = onOpenOrder,
    )
}
