package com.evenro.eventbooking.feature.subscriptions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.Formatters
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.CoverImage
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroSegmentedControl
import com.evenro.eventbooking.core.designsystem.component.EvenroSheet
import com.evenro.eventbooking.core.designsystem.component.EvenroTag
import com.evenro.eventbooking.core.designsystem.component.EvenroTagTone
import com.evenro.eventbooking.core.designsystem.component.HeartButton
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.SheetActionRow
import com.evenro.eventbooking.core.designsystem.component.SheetHeader
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.RuleCatalog
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.TargetType

@Composable
fun SubscriptionsScreen(
    state: SubscriptionsUiState,
    onBack: () -> Unit,
    onNotificationsClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onSelectTab: (SubscriptionTab) -> Unit,
    onOpenSubscription: (Subscription) -> Unit,
    onOpenActionSheet: (String) -> Unit,
    onCloseActionSheet: () -> Unit,
    onOpenRules: (String) -> Unit,
    onCloseRules: () -> Unit,
    onToggleRule: (Int) -> Unit,
    onSaveRules: () -> Unit,
    onCancelSubscription: (Subscription) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(
            title = stringResource(R.string.subs_title),
            onBack = onBack,
            actions = {
                EvenroIconButton(
                    iconRes = R.drawable.ic_notifications,
                    contentDescription = stringResource(R.string.cd_notifications),
                    onClick = onNotificationsClick,
                )
            },
        )
        SubscriptionsNoteBanner()
        val currentTab = (state as? SubscriptionsUiState.Content)?.tab ?: SubscriptionTab.EVENTS
        EvenroSegmentedControl(
            options = SubscriptionTab.entries,
            selected = currentTab,
            onSelect = onSelectTab,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            label = { tab -> stringResource(tab.labelRes) },
        )
        when (state) {
            SubscriptionsUiState.Loading -> SkeletonList(itemCount = 3, thumbSize = 72.dp)
            is SubscriptionsUiState.Error -> ErrorStateView(
                title = stringResource(R.string.subs_error_title),
                description = stringResource(R.string.subs_error_desc),
                onRetry = onRetry,
                retryLabel = stringResource(R.string.subs_retry),
            )
            is SubscriptionsUiState.Content -> {
                val isOrganizerTab = state.tab == SubscriptionTab.ORGANIZERS
                val list = if (isOrganizerTab) state.organizers else state.events
                if (list.isEmpty()) {
                    EmptyStateView(
                        title = stringResource(
                            if (isOrganizerTab) R.string.subs_empty_organizers_title else R.string.subs_empty_events_title,
                        ),
                        description = stringResource(
                            if (isOrganizerTab) R.string.subs_empty_organizers_desc else R.string.subs_empty_events_desc,
                        ),
                        illustrationRes = R.drawable.img_empty_subscriptions,
                        iconRes = null,
                        actionLabel = stringResource(R.string.subs_discover),
                        onAction = onDiscoverClick,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = list,
                            key = { it.id },
                            contentType = { "subscription_card" },
                        ) { subscription ->
                            SubscriptionCard(
                                subscription = subscription,
                                isOrganizer = isOrganizerTab,
                                onOpen = { onOpenSubscription(subscription) },
                                onCancel = { onCancelSubscription(subscription) },
                                onMore = { onOpenActionSheet(subscription.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    val content = state as? SubscriptionsUiState.Content ?: return
    val actionTarget = content.actionTargetId?.let { id ->
        (content.events + content.organizers).firstOrNull { it.id == id }
    }
    if (actionTarget != null) {
        val isOrganizer = TargetType.fromApiValue(actionTarget.targetType) == TargetType.ORGANIZER
        EvenroSheet(onDismiss = onCloseActionSheet) {
            SheetHeader(
                kicker = stringResource(
                    if (isOrganizer) R.string.subs_action_kicker_organizer else R.string.subs_action_kicker_event,
                ),
                title = subscriptionTitle(actionTarget),
                subtitle = stringResource(
                    if (isOrganizer) R.string.subs_action_subtitle_organizer else R.string.subs_action_subtitle_event,
                ),
                onClose = onCloseActionSheet,
            )
            SheetActionRow(
                iconRes = R.drawable.ic_notifications,
                text = stringResource(R.string.subs_action_rules),
                onClick = { onOpenRules(actionTarget.id) },
            )
            SheetActionRow(
                iconRes = R.drawable.ic_close,
                text = stringResource(R.string.subs_action_cancel),
                danger = true,
                onClick = { onCancelSubscription(actionTarget) },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    val editor = content.rulesEditor
    if (editor != null) {
        val isOrganizer = TargetType.fromApiValue(editor.subscription.targetType) == TargetType.ORGANIZER
        EvenroSheet(onDismiss = onCloseRules) {
            SheetHeader(
                kicker = stringResource(
                    if (isOrganizer) R.string.subs_rules_kicker_organizer else R.string.subs_rules_kicker_event,
                ),
                title = stringResource(R.string.subs_rules_title),
                subtitle = subscriptionTitle(editor.subscription),
                onClose = onCloseRules,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                editor.items.forEachIndexed { index, item ->
                    RuleRow(
                        index = index,
                        enabled = item.enabled,
                        mandatory = item.mandatory,
                        title = stringResource(item.spec.titleRes),
                        description = stringResource(item.spec.descRes),
                        iconRes = item.spec.iconRes,
                        switchEnabled = !editor.isSaving && !item.mandatory,
                        onToggle = { onToggleRule(index) },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EvenroColors.PrimaryWash)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications),
                        contentDescription = null,
                        tint = EvenroColors.Primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.subs_rules_note),
                        style = EvenroType.Hint,
                        color = EvenroColors.TextSecondary,
                    )
                }
                if (editor.error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InlineAlert(
                        text = editor.error.asString(),
                        tone = AlertTone.Danger,
                        iconRes = R.drawable.ic_error_fill,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            EvenroButton(
                text = stringResource(if (editor.isSaving) R.string.subs_rules_saving else R.string.subs_rules_save),
                onClick = onSaveRules,
                loading = editor.isSaving,
                enabled = !editor.isSaving,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun SubscriptionsNoteBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(EvenroColors.PrimaryWash)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(EvenroColors.PrimarySoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notifications),
                contentDescription = null,
                tint = EvenroColors.Primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.subs_note_title),
                color = EvenroColors.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.subs_note_desc),
                style = EvenroType.Hint,
                color = EvenroColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun subscriptionTitle(subscription: Subscription): String {
    val isOrganizer = TargetType.fromApiValue(subscription.targetType) == TargetType.ORGANIZER
    val title = subscription.target?.title
    if (!title.isNullOrBlank()) return title
    return stringResource(
        if (isOrganizer) R.string.subs_unknown_organizer else R.string.subs_unknown_event,
    )
}

@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    isOrganizer: Boolean,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    onMore: () -> Unit,
) {
    val target = subscription.target
    val title = subscriptionTitle(subscription)
    val metaText = if (isOrganizer) {
        target?.subtitle?.takeIf { it.isNotBlank() }
            ?: target?.organizerBio?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.subs_organizer_meta)
    } else {
        val meta = Formatters.formatSubscriptionMeta(target?.startTime, target?.endTime, target?.venueName)
        if (target == null) stringResource(R.string.subs_meta_unknown) else meta
    }
    val ruleSummary = Formatters.formatRuleSummary(RuleCatalog.summaryItems(subscription.rules), isOrganizer)
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val imageUrl = if (isOrganizer) {
                    target?.organizerAvatarUrl ?: target?.coverUrl
                } else {
                    target?.coverUrl ?: target?.organizerAvatarUrl
                }
                CoverImage(
                    url = imageUrl,
                    fallbackRes = if (isOrganizer) R.drawable.avatar_organizer else R.drawable.event_music_festival,
                    contentDescription = stringResource(R.string.cd_cover_of, title),
                    modifier = Modifier.size(72.dp),
                    shape = if (isOrganizer) RoundedCornerShape(16.dp) else RoundedCornerShape(12.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = title,
                            style = EvenroType.CardTitle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        HeartButton(
                            active = true,
                            onClick = onCancel,
                            buttonSize = 30.dp,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = metaText,
                        style = EvenroType.Hint,
                        color = EvenroColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications),
                            contentDescription = null,
                            tint = EvenroColors.Primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ruleSummary,
                            style = EvenroType.Hint,
                            color = EvenroColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(EvenroColors.Line))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                EvenroTag(
                    text = stringResource(
                        if (isOrganizer) R.string.subs_tag_organizer else R.string.subs_tag_event,
                    ),
                    tone = EvenroTagTone.Soft,
                    iconRes = R.drawable.ic_check,
                )
                EvenroIconButton(
                    iconRes = R.drawable.ic_more_vert,
                    contentDescription = stringResource(R.string.subs_action_more_cd, title),
                    onClick = onMore,
                    buttonSize = 32.dp,
                    iconSize = 18.dp,
                    tint = EvenroColors.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun RuleRow(
    index: Int,
    enabled: Boolean,
    mandatory: Boolean,
    title: String,
    description: String,
    iconRes: Int,
    switchEnabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(EvenroColors.PrimaryWash),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = EvenroColors.Primary,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = EvenroColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                if (mandatory) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(EvenroColors.PrimaryWash)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = null,
                            tint = EvenroColors.Primary,
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = stringResource(R.string.subs_rules_mandatory),
                            color = EvenroColors.Primary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = EvenroType.Hint)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = enabled || mandatory,
            onCheckedChange = { onToggle() },
            enabled = switchEnabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EvenroColors.Surface,
                checkedTrackColor = EvenroColors.Primary,
                uncheckedThumbColor = EvenroColors.Surface,
                uncheckedTrackColor = EvenroColors.LineStrong,
                uncheckedBorderColor = Color.Transparent,
                disabledCheckedThumbColor = EvenroColors.Surface,
                disabledCheckedTrackColor = EvenroColors.Primary.copy(alpha = 0.45f),
                disabledUncheckedThumbColor = EvenroColors.Surface,
                disabledUncheckedTrackColor = EvenroColors.LineStrong,
            ),
        )
    }
}
