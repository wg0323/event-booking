package com.evenro.eventbooking.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun SelectCityRoute(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: SelectCityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val relocateTip = stringResource(R.string.msg_locate_tip)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SelectCityEvent.Done) {
                onDone()
            }
        }
    }
    androidx.compose.foundation.layout.Box {
        SelectCityScreen(
            state = state,
            onSelectCity = viewModel::selectCity,
            onSelectCountry = viewModel::selectCountry,
            onRelocateClick = { messageController.show(relocateTip) },
            onFinish = viewModel::finish,
            onSkip = viewModel::skip,
            onBack = onBack,
        )
        com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost(
            controller = messageController,
            modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
        )
    }
}
