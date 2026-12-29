package com.evenro.eventbooking.feature.order

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun OrderDetailRoute(
    onBack: () -> Unit,
    onOpenCashier: (String, String) -> Unit,
    viewModel: OrderDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message -> messageController.show(message.resolve(context)) }
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is OrderDetailEvent.OpenCashier -> onOpenCashier(event.orderId, event.paymentNo)
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        OrderDetailScreen(
            state = state,
            onBack = onBack,
            onRetry = viewModel::retry,
            onCancel = viewModel::cancelOrder,
            onPayNow = viewModel::payNow,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
