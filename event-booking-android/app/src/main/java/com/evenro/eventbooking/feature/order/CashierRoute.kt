package com.evenro.eventbooking.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CashierRoute(
    onBack: () -> Unit,
    onPaid: (String) -> Unit,
    onOpenOrder: (String) -> Unit,
    viewModel: CashierViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CashierEvent.Paid -> onPaid(event.orderId)
            }
        }
    }
    CashierScreen(
        state = state,
        onBack = onBack,
        onPaySuccess = viewModel::paySuccess,
        onPayFail = viewModel::payFail,
        onRetryPay = viewModel::retryPay,
        onOpenOrder = { onOpenOrder(state.orderId) },
    )
}
