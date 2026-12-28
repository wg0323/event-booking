package com.evenro.eventbooking.feature.notifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.common.RouteResolver
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun NotificationsRoute(
    onBack: () -> Unit,
    onEventClick: (String) -> Unit,
    onDiscoverClick: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 回到前台时静默刷新未读与列表
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onScreenResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is NotificationsEvent.Message -> messageController.show(event.message.resolve(context))
                is NotificationsEvent.OpenRoute -> {
                    val eventId = RouteResolver.eventIdFromRoutePath(event.routePath)
                    if (eventId != null) {
                        onEventClick(eventId)
                    }
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        NotificationsScreen(
            state = state,
            onBack = onBack,
            onMarkAllRead = viewModel::markAllRead,
            onRefresh = viewModel::refresh,
            onRetry = viewModel::retry,
            onNotificationClick = viewModel::onNotificationClick,
            onLoadMore = viewModel::loadMore,
            onDiscoverClick = onDiscoverClick,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
