package com.evenro.eventbooking.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.model.UserProfile

@Composable
fun SignInRoute(
    expired: Boolean,
    resetDone: Boolean,
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    onForgotPassword: () -> Unit,
    onGuestBrowse: () -> Unit,
    onAuthenticated: (UserProfile, String?) -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthNavEvent.ToMain) {
                onAuthenticated(event.user, event.pendingRoute)
            }
        }
    }
    SignInScreen(
        state = state,
        expired = expired,
        resetDone = resetDone,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onForgotPassword = onForgotPassword,
        onSignUp = onSignUp,
        onGuestBrowse = onGuestBrowse,
        onBack = onBack,
    )
}
