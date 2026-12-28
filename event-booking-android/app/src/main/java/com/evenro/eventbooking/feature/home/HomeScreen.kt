package com.evenro.eventbooking.feature.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.Avatar
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EventCard
import com.evenro.eventbooking.core.designsystem.component.EventRow
import com.evenro.eventbooking.core.designsystem.component.EvenroChip
import com.evenro.eventbooking.core.designsystem.component.EvenroChipLook
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButtonStyle
import com.evenro.eventbooking.core.designsystem.component.HeartButton
import com.evenro.eventbooking.core.designsystem.component.SectionHeader
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.UserProfile
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onCategorySelected: (String?) -> Unit,
    onEventClick: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        HomeUiState.Loading -> HomeLoading(modifier = modifier)
        is HomeUiState.Error -> HomeError(message = state.message.asString(), onRetry = onRetry, modifier = modifier)
        is HomeUiState.Content -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize().background(EvenroColors.Bg),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "hero", contentType = "hero") {
                    HomeHero(
                        user = state.user,
                        unreadCount = state.unreadCount,
                        events = state.events,
                        subscribedIds = state.subscribedIds,
                        onNotificationsClick = onNotificationsClick,
                        onSubscriptionsClick = onSubscriptionsClick,
                        onSearchClick = onSearchClick,
                        onFilterClick = onFilterClick,
                        onEventClick = onEventClick,
                        onToggleSubscribe = onToggleSubscribe,
                    )
                }
                item(key = "categories", contentType = "categories") {
                    HomeCategories(
                        selectedCategory = state.selectedCategory,
                        onCategorySelected = onCategorySelected,
                        onFilterClick = onFilterClick,
                    )
                }
                item(key = "recent_header", contentType = "section_header") {
                    SectionHeader(
                        title = stringResource(R.string.home_recent_title),
                        actionText = stringResource(R.string.home_view_all),
                        onAction = onViewAllClick,
                        modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                    )
                }
                if (state.events.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
                        EmptyStateView(
                            title = stringResource(R.string.home_empty_title),
                            description = stringResource(R.string.home_empty_desc),
                            iconRes = R.drawable.ic_event_busy_fill,
                        )
                    }
                } else {
                    items(
                        items = state.events,
                        key = { "recent_${it.id}" },
                        contentType = { "event_row" },
                    ) { event ->
                        EventRow(
                            event = event,
                            onClick = { onEventClick(event.id) },
                            subscribed = event.id in state.subscribedIds,
                            onToggleSubscribe = { onToggleSubscribe(event.id) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHero(
    user: UserProfile?,
    unreadCount: Int,
    events: List<EventSummary>,
    subscribedIds: Set<String>,
    onNotificationsClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = user?.displayName?.takeIf { it.isNotBlank() }
    val greeting = greetingText(displayName)
    val avatarDescription = stringResource(
        if (displayName != null) R.string.home_cd_avatar else R.string.cd_avatar,
        displayName ?: stringResource(R.string.home_guest_name),
    )
    val notifyDescription = if (unreadCount > 0) {
        stringResource(R.string.home_notify_cd, unreadCount)
    } else {
        stringResource(R.string.home_notify_cd_empty)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(EvenroColors.Ink, EvenroColors.InkSoft)))
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                url = user?.avatarUrl,
                fallbackRes = R.drawable.avatar_user,
                size = 42.dp,
                contentDescription = avatarDescription,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    color = EvenroColors.OnDarkMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_title),
                    color = EvenroColors.Surface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                )
            }
            Box {
                EvenroIconButton(
                    iconRes = R.drawable.ic_notifications,
                    contentDescription = notifyDescription,
                    onClick = onNotificationsClick,
                    tint = EvenroColors.Surface,
                    style = EvenroIconButtonStyle.Plain,
                )
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(EvenroColors.Primary)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                            color = EvenroColors.Surface,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            onClick = onSearchClick,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            color = EvenroColors.Surface,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(46.dp).padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = EvenroColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.home_search_placeholder),
                    color = EvenroColors.TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                EvenroIconButton(
                    iconRes = R.drawable.ic_tune,
                    contentDescription = stringResource(R.string.cd_filter),
                    onClick = onFilterClick,
                    buttonSize = 34.dp,
                    iconSize = 18.dp,
                    tint = EvenroColors.Ink,
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        SectionHeader(
            title = stringResource(R.string.home_hot_title),
            iconRes = R.drawable.ic_local_fire_department_fill,
            actionText = stringResource(R.string.home_my_subscriptions),
            onAction = onSubscriptionsClick,
            light = true,
            modifier = Modifier.padding(start = 16.dp, end = 10.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (events.isEmpty()) {
            Text(
                text = stringResource(R.string.home_empty_title),
                color = EvenroColors.OnDarkMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            )
        } else {
            val hotEvents = events.take(6)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    items = hotEvents,
                    key = { _, event -> "hot_${event.id}" },
                    contentType = { _, _ -> "event_card" },
                ) { index, event ->
                    val tag = if (index == 0) {
                        stringResource(R.string.home_tag_weekly)
                    } else {
                        stringResource(EventCategory.labelResOf(event.categoryCode))
                    }
                    EventCard(
                        event = event,
                        tagText = tag,
                        onClick = { onEventClick(event.id) },
                        onBuyClick = { onEventClick(event.id) },
                        trailingAction = {
                            HeartButton(
                                active = event.id in subscribedIds,
                                onClick = { onToggleSubscribe(event.id) },
                                buttonSize = 30.dp,
                                glass = true,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCategories(
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    onFilterClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        SectionHeader(
            title = stringResource(R.string.home_category_title),
            actionText = stringResource(R.string.home_filter),
            onAction = onFilterClick,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "category_all", contentType = "chip") {
                EvenroChip(
                    text = stringResource(R.string.category_all),
                    selected = selectedCategory == null,
                    onClick = { onCategorySelected(null) },
                    iconRes = R.drawable.ic_event_fill,
                    look = EvenroChipLook.Solid,
                )
            }
            items(
                items = EventCategory.entries,
                key = { "category_${it.code}" },
                contentType = { "chip" },
            ) { category ->
                EvenroChip(
                    text = stringResource(category.labelRes),
                    selected = selectedCategory == category.code,
                    onClick = { onCategorySelected(category.code) },
                    iconRes = category.iconRes,
                    look = EvenroChipLook.Solid,
                )
            }
        }
    }
}

@Composable
private fun HomeLoading(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EvenroColors.Ink, EvenroColors.InkSoft)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.home_title),
                color = EvenroColors.Surface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .background(EvenroColors.OnDarkChip),
            )
        }
        SkeletonList(itemCount = 4)
    }
}

@Composable
private fun HomeError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvenroColors.Bg)
            .statusBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.home_title),
            style = EvenroType.PageTitle,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
        ErrorStateView(
            title = stringResource(R.string.error_load_failed),
            description = message,
            onRetry = onRetry,
        )
    }
}

@Composable
private fun greetingText(name: String?): String {
    if (name.isNullOrBlank()) return stringResource(R.string.home_greeting_guest)
    val hour = remember { LocalTime.now().hour }
    val res = when (hour) {
        in 5..10 -> R.string.home_greeting_morning
        in 11..13 -> R.string.home_greeting_noon
        in 14..17 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    return stringResource(res, name)
}
