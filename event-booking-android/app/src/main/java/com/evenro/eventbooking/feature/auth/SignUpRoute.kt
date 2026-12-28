package com.evenro.eventbooking.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SignUpRoute(
    onBack: () -> Unit,
    onGoSignIn: () -> Unit,
    onRegistered: (email: String, resendAfterSeconds: Int) -> Unit,
    viewModel: SignUpViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthNavEvent.ToVerifyEmail) {
                onRegistered(event.email, event.resendAfterSeconds)
            }
        }
    }
    SignUpScreen(
        state = state,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onAgreedChange = viewModel::onAgreedChange,
        onSubmit = viewModel::submit,
        onBack = onBack,
        onGoSignIn = onGoSignIn,
    )
}
