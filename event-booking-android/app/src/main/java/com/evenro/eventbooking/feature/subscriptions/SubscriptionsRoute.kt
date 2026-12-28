package com.evenro.eventbooking.feature.subscriptions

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
import com.evenro.eventbooking.core.common.resolve
import com.evenro.eventbooking.core.designsystem.component.EvenroMessageHost
import com.evenro.eventbooking.core.designsystem.component.rememberMessageController
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.TargetType

@Composable
fun SubscriptionsRoute(
    onBack: () -> Unit,
    onNotificationsClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onOrganizerClick: (String) -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageController = rememberMessageController()
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SubscriptionsEvent.Message -> messageController.show(event.message.resolve(context))
                is SubscriptionsEvent.RulesSaved -> messageController.show(event.message.resolve(context))
                is SubscriptionsEvent.Cancelled -> messageController.show(
                    message = event.message.resolve(context),
                    actionLabel = undoLabel,
                    onAction = { viewModel.resubscribe(event.undone) },
                )
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        SubscriptionsScreen(
            state = state,
            onBack = onBack,
            onNotificationsClick = onNotificationsClick,
            onDiscoverClick = onDiscoverClick,
            onSelectTab = viewModel::selectTab,
            onOpenSubscription = { subscription: Subscription ->
                if (TargetType.fromApiValue(subscription.targetType) == TargetType.ORGANIZER) {
                    onOrganizerClick(subscription.targetId)
                } else {
                    onEventClick(subscription.targetId)
                }
            },
            onOpenActionSheet = viewModel::openActionSheet,
            onCloseActionSheet = viewModel::closeActionSheet,
            onOpenRules = viewModel::openRules,
            onCloseRules = viewModel::closeRules,
            onToggleRule = viewModel::toggleRule,
            onSaveRules = viewModel::saveRules,
            onCancelSubscription = viewModel::cancelSubscription,
            onRetry = viewModel::retry,
        )
        EvenroMessageHost(
            controller = messageController,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
