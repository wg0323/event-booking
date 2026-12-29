package com.evenro.eventbooking.feature.eventdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun EventDetailRoute(
    onBack: () -> Unit,
    onOrganizerClick: (String) -> Unit,
    onRequireLogin: (eventId: String) -> Unit,
    onBuyClick: (eventId: String) -> Unit,
    viewModel: EventDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val shareTip = stringResource(R.string.msg_share_tip)

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            messageController.show(message.resolve(context))
        }
    }
    LaunchedEffect(Unit) {
        viewModel.requireLogin.collect { eventId ->
            onRequireLogin(eventId)
        }
    }
    val canBuy = (state as? EventDetailUiState.Content)?.isLoggedIn == true
    Box(modifier = Modifier.fillMaxSize()) {
        EventDetailScreen(
            state = state,
            onBack = onBack,
            onRetry = viewModel::retry,
            onToggleSubscribe = viewModel::toggleSubscription,
            onOrganizerClick = onOrganizerClick,
            onShareClick = { messageController.show(shareTip) },
            onBuyClick = { if (canBuy) onBuyClick(viewModel.eventId) else onRequireLogin(viewModel.eventId) },
            onRetryPrice = viewModel::retry,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
