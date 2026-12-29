package com.evenro.eventbooking.feature.profile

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
import com.evenro.eventbooking.core.designsystem.component.BottomTab
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun ProfileRoute(
    onLoginClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOrdersClick: (String) -> Unit,
    onEditClick: () -> Unit,
    onLoggedOut: () -> Unit,
    onTabClick: (BottomTab) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
            if (event is ProfileEvent.LoggedOut) {
                onLoggedOut()
            }
        }
    }
    val isLoggedIn = (state as? ProfileUiState.Content)?.isLoggedIn == true
    Box(modifier = Modifier.fillMaxSize()) {
        ProfileScreen(
            state = state,
            onLoginClick = onLoginClick,
            onSubscriptionsClick = { if (isLoggedIn) onSubscriptionsClick() else onLoginClick() },
            onNotificationsClick = { if (isLoggedIn) onNotificationsClick() else onLoginClick() },
            onOrdersClick = { tab -> if (isLoggedIn) onOrdersClick(tab) else onLoginClick() },
            onEditClick = onEditClick,
            onRetry = viewModel::retry,
            onConfirmLogout = viewModel::logout,
            onTabClick = onTabClick,
            onTip = { resId -> messageController.show(context.getString(resId)) },
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
