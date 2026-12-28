package com.evenro.eventbooking.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SelectInterestsRoute(
    onBack: () -> Unit,
    onNext: () -> Unit,
    viewModel: SelectInterestsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SelectInterestsEvent.Next) {
                onNext()
            }
        }
    }
    SelectInterestsScreen(
        state = state,
        onToggle = viewModel::toggle,
        onNext = viewModel::next,
        onSkip = viewModel::skip,
        onBack = onBack,
    )
}
