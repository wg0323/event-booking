package com.evenro.eventbooking.feature.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroSegmentedControl
import com.evenro.eventbooking.core.designsystem.component.EvenroTag
import com.evenro.eventbooking.core.designsystem.component.EvenroTagTone
import com.evenro.eventbooking.core.designsystem.component.EventRow
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun EventsScreen(
    state: EventsUiState,
    selectedScope: EventsScope,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onScopeSelected: (EventsScope) -> Unit,
    onEventClick: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(
            title = stringResource(R.string.events_title),
            onBack = onBack,
            actions = {
                EvenroIconButton(
                    iconRes = R.drawable.ic_search,
                    contentDescription = stringResource(R.string.cd_search),
                    onClick = onSearchClick,
                )
                EvenroIconButton(
                    iconRes = R.drawable.ic_tune,
                    contentDescription = stringResource(R.string.cd_filter),
                    onClick = onFilterClick,
                )
            },
        )
        EvenroSegmentedControl(
            options = EventsScope.entries,
            selected = selectedScope,
            onSelect = onScopeSelected,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            label = { scope ->
                stringResource(
                    if (scope == EventsScope.UPCOMING) R.string.events_tab_upcoming else R.string.events_tab_past,
                )
            },
        )
        when (state) {
            EventsUiState.Loading -> SkeletonList(itemCount = 4)
            is EventsUiState.Error -> ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
            is EventsUiState.Content -> EventsContent(
                state = state,
                onEventClick = onEventClick,
                onToggleSubscribe = onToggleSubscribe,
                onLoadMore = onLoadMore,
                onRetry = onRetry,
            )
        }
    }
}

@Composable
private fun EventsContent(
    state: EventsUiState.Content,
    onEventClick: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val isPast = state.scope == EventsScope.PAST
    if (state.items.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmptyStateView(
                title = stringResource(
                    if (isPast) R.string.events_empty_past_title else R.string.events_empty_upcoming_title,
                ),
                description = stringResource(
                    if (isPast) R.string.events_empty_past_desc else R.string.events_empty_upcoming_desc,
                ),
                iconRes = R.drawable.ic_event_busy_fill,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
            )
            if (isPast) {
                Text(
                    text = stringResource(R.string.events_past_hint),
                    style = EvenroType.Hint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        items(
            items = state.items,
            key = { "${state.scope.name}_${it.id}" },
            contentType = { "event_row" },
        ) { event ->
            EventRow(
                event = event,
                onClick = { onEventClick(event.id) },
                subscribed = if (isPast) null else event.id in state.subscribedIds,
                onToggleSubscribe = if (isPast) null else ({ onToggleSubscribe(event.id) }),
                forcePastStyle = isPast,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
            )
        }
        item(key = "footer_${state.scope.name}", contentType = "footer") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when {
                    state.hasMore -> EvenroButton(
                        text = stringResource(
                            if (state.loadMoreFailed) R.string.events_load_more_failed else R.string.events_load_more,
                        ),
                        onClick = onLoadMore,
                        style = EvenroButtonStyle.Ghost,
                        loading = state.isLoadingMore,
                        enabled = !state.isLoadingMore,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    else -> {
                        EvenroTag(
                            text = stringResource(R.string.events_no_more, state.items.size),
                            tone = EvenroTagTone.Neutral,
                        )
                        if (isPast) {
                            Text(
                                text = stringResource(R.string.events_past_hint),
                                style = EvenroType.Hint,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
