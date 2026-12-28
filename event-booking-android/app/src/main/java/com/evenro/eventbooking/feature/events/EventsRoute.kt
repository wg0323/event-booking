package com.evenro.eventbooking.feature.events

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun EventsRoute(
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onRequireLogin: () -> Unit,
    viewModel: EventsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedScope by rememberSaveable { mutableStateOf(EventsScope.UPCOMING) }
    val messageController = rememberMessageController()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            messageController.show(message.resolve(context))
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        EventsScreen(
            state = state,
            selectedScope = selectedScope,
            onBack = onBack,
            onSearchClick = onSearchClick,
            onFilterClick = onFilterClick,
            onScopeSelected = { scope ->
                selectedScope = scope
                viewModel.selectScope(scope)
            },
            onEventClick = onEventClick,
            onToggleSubscribe = { eventId ->
                val current = state
                if (current is EventsUiState.Content && !current.isLoggedIn) {
                    onRequireLogin()
                } else {
                    viewModel.toggleSubscribe(eventId)
                }
            },
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
