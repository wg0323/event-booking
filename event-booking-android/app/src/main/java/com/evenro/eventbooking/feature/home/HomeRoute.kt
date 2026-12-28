package com.evenro.eventbooking.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.BottomTab
import com.evenro.eventbooking.core.designsystem.component.EvenroBottomNav
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun HomeRoute(
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onRequireLogin: (pendingRoute: String) -> Unit,
    onTabClick: (BottomTab) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentState = state
    val messageController = rememberMessageController()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            messageController.show(message.resolve(context))
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                state = state,
                onRefresh = viewModel::refresh,
                onRetry = viewModel::retry,
                onSearchClick = onSearchClick,
                onFilterClick = onFilterClick,
                onNotificationsClick = {
                    val content = currentState
                    if (content is HomeUiState.Content && !content.isLoggedIn) {
                        onRequireLogin(com.evenro.eventbooking.app.AppRoutes.NOTIFICATIONS)
                    } else {
                        onNotificationsClick()
                    }
                },
                onSubscriptionsClick = {
                    val content = currentState
                    if (content is HomeUiState.Content && !content.isLoggedIn) {
                        onRequireLogin(com.evenro.eventbooking.app.AppRoutes.SUBSCRIPTIONS)
                    } else {
                        onSubscriptionsClick()
                    }
                },
                onCategorySelected = viewModel::onCategorySelected,
                onEventClick = onEventClick,
                onToggleSubscribe = { eventId ->
                    val current = currentState
                    if (current is HomeUiState.Content && !current.isLoggedIn) {
                        onRequireLogin(com.evenro.eventbooking.app.AppRoutes.HOME)
                    } else {
                        viewModel.toggleSubscribe(eventId)
                    }
                },
                onViewAllClick = onViewAllClick,
                modifier = Modifier.weight(1f),
            )
            EvenroBottomNav(
                activeTab = BottomTab.Home,
                onTabClick = onTabClick,
            )
        }
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 76.dp),
        )
    }
}
