package com.evenro.eventbooking.feature.profile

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
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController

@Composable
fun EditProfileRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.edit_saved)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is EditProfileEvent.Saved) {
                messageController.show(savedMessage)
                onSaved()
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        EditProfileScreen(
            state = state,
            avatarUrl = null,
            onDisplayNameChange = viewModel::onDisplayNameChange,
            onBioChange = viewModel::onBioChange,
            onCitySelected = viewModel::onCitySelected,
            onToggleInterest = viewModel::toggleInterest,
            onSave = viewModel::save,
            onBack = onBack,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
