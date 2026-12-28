package com.evenro.eventbooking.feature.organizer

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
fun OrganizerRoute(
    onBack: () -> Unit,
    onEventClick: (String) -> Unit,
    onRequireLogin: (organizerId: String) -> Unit,
    onOpenSubscriptions: () -> Unit,
    viewModel: OrganizerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val messageTip = stringResource(R.string.msg_stage3_message)

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            messageController.show(message.resolve(context))
        }
    }
    LaunchedEffect(Unit) {
        viewModel.requireLogin.collect { organizerId ->
            onRequireLogin(organizerId)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        OrganizerScreen(
            state = state,
            onBack = onBack,
            onRetry = viewModel::retry,
            onEventClick = onEventClick,
            onSubscribeClick = viewModel::subscribe,
            onConfirmUnsubscribe = viewModel::unsubscribe,
            onLoadMoreEvents = viewModel::loadMoreEvents,
            onMessageClick = { messageController.show(messageTip) },
            onOpenSubscriptions = onOpenSubscriptions,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
