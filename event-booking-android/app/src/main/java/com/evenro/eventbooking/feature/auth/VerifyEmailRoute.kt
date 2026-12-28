package com.evenro.eventbooking.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.core.model.UserProfile

@Composable
fun VerifyEmailRoute(
    onBack: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToSignIn: () -> Unit,
    onAuthenticated: (UserProfile, String?) -> Unit,
    viewModel: VerifyEmailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthNavEvent.ToMain) {
                onAuthenticated(event.user, event.pendingRoute)
            }
        }
    }
    VerifyEmailScreen(
        email = viewModel.email,
        state = state,
        onCodeChange = viewModel::onCodeChange,
        onSubmit = viewModel::submit,
        onResend = viewModel::resend,
        onBack = onBack,
        onChangeEmail = onChangeEmail,
        onBackToSignIn = onBackToSignIn,
    )
}
