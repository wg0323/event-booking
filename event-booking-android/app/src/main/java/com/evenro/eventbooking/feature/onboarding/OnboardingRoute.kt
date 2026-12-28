package com.evenro.eventbooking.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun OnboardingRoute(
    onIntroFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    OnboardingScreen(
        step = step,
        onStepChange = { step = it },
        onSkip = { viewModel.completeIntro(onIntroFinished) },
        onFinish = { viewModel.completeIntro(onIntroFinished) },
        modifier = modifier,
    )
}
