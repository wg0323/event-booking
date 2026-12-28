package com.evenro.eventbooking.feature.organizer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.Avatar
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EventRow
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroDivider
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroSheet
import com.evenro.eventbooking.core.designsystem.component.LoadingStateView
import com.evenro.eventbooking.core.designsystem.component.SheetActionRow
import com.evenro.eventbooking.core.designsystem.component.SheetHeader
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

private enum class OrganizerTab(val labelRes: Int) {
    ABOUT(R.string.organizer_tab_about),
    EVENTS(R.string.organizer_tab_events),
}

@Composable
fun OrganizerScreen(
    state: OrganizerUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEventClick: (String) -> Unit,
    onSubscribeClick: () -> Unit,
    onConfirmUnsubscribe: () -> Unit,
    onLoadMoreEvents: () -> Unit,
    onMessageClick: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(OrganizerTab.EVENTS) }
    var showManageSheet by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(
            title = stringResource(R.string.organizer_title),
            onBack = onBack,
            actions = {
                if (state is OrganizerUiState.Content && state.subscribed) {
                    EvenroIconButton(
                        iconRes = R.drawable.ic_more_vert,
                        contentDescription = stringResource(R.string.organizer_more_cd),
                        onClick = { showManageSheet = true },
                    )
                }
            },
        )
        when (state) {
            OrganizerUiState.Loading -> LoadingStateView(label = stringResource(R.string.state_loading))
            is OrganizerUiState.Error -> ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
            is OrganizerUiState.Content -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            ) {
                val organizer = state.organizer
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val avatarDescription = stringResource(R.string.organizer_cd_avatar, organizer.name)
                    Avatar(
                        url = organizer.avatarUrl,
                        fallbackRes = R.drawable.avatar_organizer,
                        size = 84.dp,
                        contentDescription = avatarDescription,
                        borderWidth = 3.dp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = organizer.name.ifBlank { stringResource(R.string.organizer_default_name) },
                        color = EvenroColors.Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_place),
                            contentDescription = null,
                            tint = EvenroColors.TextMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = organizer.bio?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.organizer_meta_default),
                            style = EvenroType.BodySmall,
                            color = EvenroColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    OrganizerStat(
                        value = state.subscriberCount.toString(),
                        label = stringResource(R.string.organizer_stat_subscribers),
                        modifier = Modifier.weight(1f),
                    )
                    OrganizerStat(
                        value = organizer.eventCount.toString(),
                        label = stringResource(R.string.organizer_stat_events),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EvenroButton(
                        text = stringResource(
                            if (state.subscribed) R.string.organizer_subscribed else R.string.organizer_subscribe,
                        ),
                        onClick = {
                            if (state.subscribed) showManageSheet = true else onSubscribeClick()
                        },
                        style = if (state.subscribed) EvenroButtonStyle.Soft else EvenroButtonStyle.Primary,
                        loading = state.isTogglingSubscription,
                        enabled = !state.isTogglingSubscription,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(
                                    if (state.subscribed) R.drawable.ic_check else R.drawable.ic_add,
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    EvenroButton(
                        text = stringResource(R.string.organizer_message),
                        onClick = onMessageClick,
                        style = EvenroButtonStyle.Ghost,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_chat),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    OrganizerTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(tab.labelRes),
                                color = if (selected) EvenroColors.Primary else EvenroColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) EvenroColors.Primary else EvenroColors.Bg),
                            )
                        }
                    }
                }
                EvenroDivider()
                if (activeTab == OrganizerTab.EVENTS) {
                    OrganizerEventsPanel(
                        state = state,
                        onEventClick = onEventClick,
                        onLoadMoreEvents = onLoadMoreEvents,
                    )
                } else {
                    OrganizerAboutPanel(name = organizer.name, bio = organizer.bio)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showManageSheet && state is OrganizerUiState.Content) {
        EvenroSheet(onDismiss = { showManageSheet = false }) {
            SheetHeader(
                kicker = stringResource(R.string.organizer_subscribed_kicker),
                title = state.organizer.name.ifBlank { stringResource(R.string.organizer_default_name) },
                subtitle = stringResource(R.string.organizer_sheet_subtitle),
                onClose = { showManageSheet = false },
            )
            SheetActionRow(
                iconRes = R.drawable.ic_notifications,
                text = stringResource(R.string.organizer_sheet_rules),
                onClick = {
                    showManageSheet = false
                    onOpenSubscriptions()
                },
            )
            SheetActionRow(
                iconRes = R.drawable.ic_close,
                text = stringResource(R.string.organizer_sheet_cancel),
                danger = true,
                onClick = {
                    showManageSheet = false
                    onConfirmUnsubscribe()
                },
            )
            Spacer(modifier = Modifier.height(6.dp))
            EvenroButton(
                text = stringResource(R.string.organizer_sheet_keep),
                onClick = { showManageSheet = false },
                style = EvenroButtonStyle.Ghost,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun OrganizerStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = EvenroColors.Ink,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = EvenroType.Hint)
    }
}

@Composable
private fun OrganizerEventsPanel(
    state: OrganizerUiState.Content,
    onEventClick: (String) -> Unit,
    onLoadMoreEvents: () -> Unit,
) {
    if (state.events.isEmpty()) {
        EmptyStateView(
            title = stringResource(R.string.organizer_no_events),
            description = null,
            iconRes = R.drawable.ic_event_busy_fill,
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.events.forEach { event ->
            EventRow(
                event = event,
                onClick = { onEventClick(event.id) },
                subscribed = null,
                onToggleSubscribe = null,
            )
        }
        if (state.eventsHasMore) {
            EvenroButton(
                text = stringResource(
                    if (state.loadMoreEventsFailed) R.string.events_load_more_failed else R.string.organizer_all_events,
                    state.eventsTotal,
                ),
                onClick = onLoadMoreEvents,
                style = EvenroButtonStyle.Ghost,
                loading = state.isLoadingMoreEvents,
                enabled = !state.isLoadingMoreEvents,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OrganizerAboutPanel(name: String, bio: String?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = stringResource(R.string.organizer_about_title), style = EvenroType.SectionTitle)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bio?.takeIf { it.isNotBlank() } ?: stringResource(R.string.organizer_about_empty),
                    style = EvenroType.Body,
                )
            }
        }
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = stringResource(R.string.organizer_about_subscribe_title), style = EvenroType.SectionTitle)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = stringResource(R.string.organizer_about_subscribe_desc), style = EvenroType.Body)
            }
        }
    }
}
