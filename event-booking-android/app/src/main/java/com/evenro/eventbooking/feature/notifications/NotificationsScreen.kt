package com.evenro.eventbooking.feature.notifications

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.Formatters
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.AppNotification

data class NotificationVisual(
    @StringRes val typeLabelRes: Int,
    @DrawableRes val iconRes: Int,
    val danger: Boolean,
)

/** 通知类型 → 图标、标签与色调（阶段 1 六种模板 + 兜底）。 */
fun notificationVisualFor(notificationType: String, templateCode: String): NotificationVisual {
    val key = notificationType.ifBlank { templateCode }.uppercase()
    return when {
        key.contains("CANCEL") -> NotificationVisual(R.string.notif_type_event_cancel, R.drawable.ic_event_busy_fill, true)
        key.contains("CHANGE") -> NotificationVisual(R.string.notif_type_event_change, R.drawable.ic_event_fill, false)
        key.contains("ORGANIZER") -> NotificationVisual(R.string.notif_type_organizer_new, R.drawable.ic_campaign_fill, false)
        key.contains("STOCK") -> NotificationVisual(R.string.notif_type_stock_return, R.drawable.ic_inventory_2_fill, false)
        key.contains("ON_SALE") || key.contains("ONSALE") -> NotificationVisual(
            R.string.notif_type_on_sale,
            R.drawable.ic_confirmation_number_fill,
            false,
        )
        key.contains("REMIND") -> NotificationVisual(R.string.notif_type_event_remind, R.drawable.ic_alarm, false)
        else -> NotificationVisual(R.string.notif_type_default, R.drawable.ic_notifications, false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    onLoadMore: () -> Unit,
    onDiscoverClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unreadCount = (state as? NotificationsUiState.Content)?.data?.unreadCount ?: 0
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(
            title = stringResource(R.string.notif_title),
            onBack = onBack,
            actions = {
                EvenroIconButton(
                    iconRes = R.drawable.ic_done_all,
                    contentDescription = stringResource(R.string.notif_mark_all_read),
                    onClick = onMarkAllRead,
                    enabled = unreadCount > 0,
                    tint = if (unreadCount > 0) EvenroColors.Ink else EvenroColors.TextMuted,
                )
            },
        )
        when (state) {
            NotificationsUiState.Loading -> SkeletonList(itemCount = 4, thumbSize = 42.dp)
            is NotificationsUiState.Error -> ErrorStateView(
                title = stringResource(R.string.notif_error_title),
                description = state.message.asString(),
                onRetry = onRetry,
                retryLabel = stringResource(R.string.action_reload),
            )
            is NotificationsUiState.Content -> PullToRefreshBox(
                isRefreshing = state.data.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.data.items.isEmpty()) {
                    EmptyStateView(
                        title = stringResource(R.string.notif_empty_title),
                        description = stringResource(R.string.notif_empty_desc),
                        illustrationRes = R.drawable.img_empty_notifications,
                        iconRes = null,
                        actionLabel = stringResource(R.string.notif_discover),
                        onAction = onDiscoverClick,
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                    )
                } else {
                    NotificationsList(
                        data = state.data,
                        onNotificationClick = onNotificationClick,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationsList(
    data: NotificationsData,
    onNotificationClick: (AppNotification) -> Unit,
    onLoadMore: () -> Unit,
) {
    val unread = data.items.filter { !it.read }
    val history = data.items.filter { it.read }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
    ) {
        if (unread.isNotEmpty()) {
            item(key = "unread_header", contentType = "header") {
                NoticeListHead(title = stringResource(R.string.notif_unread), count = unread.size)
            }
            items(
                items = unread,
                key = { "unread_${it.id}" },
                contentType = { "notice" },
            ) { notification ->
                NotificationItem(
                    notification = notification,
                    onClick = { onNotificationClick(notification) },
                )
            }
        }
        if (history.isNotEmpty()) {
            item(key = "history_header", contentType = "header") {
                NoticeListHead(title = stringResource(R.string.notif_history), count = null)
            }
            items(
                items = history,
                key = { "history_${it.id}" },
                contentType = { "notice" },
            ) { notification ->
                NotificationItem(
                    notification = notification,
                    onClick = { onNotificationClick(notification) },
                )
            }
        }
        if (data.hasMore) {
            item(key = "load_more", contentType = "footer") {
                EvenroButton(
                    text = stringResource(
                        if (data.loadMoreFailed) R.string.notif_load_more_failed else R.string.events_load_more,
                    ),
                    onClick = onLoadMore,
                    style = EvenroButtonStyle.Ghost,
                    loading = data.isLoadingMore,
                    enabled = !data.isLoadingMore,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun NoticeListHead(title: String, count: Int?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = EvenroColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(EvenroColors.Primary)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text(
                    text = count.toString(),
                    color = EvenroColors.Surface,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: AppNotification,
    onClick: () -> Unit,
) {
    val visual = notificationVisualFor(notification.notificationType, notification.templateCode)
    val iconBg = if (visual.danger) EvenroColors.DangerWash else EvenroColors.PrimaryWash
    val iconTint = if (visual.danger) EvenroColors.Danger else EvenroColors.Primary
    val typeColor = if (visual.danger) EvenroColors.Danger else EvenroColors.Primary
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(visual.iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(visual.typeLabelRes),
                        color = typeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (!notification.read) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(EvenroColors.Primary)
                                .semanticsUnread(),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = Formatters.formatRelativeTime(notification.createTime),
                        color = EvenroColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notification.title,
                    color = EvenroColors.Ink,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (notification.read) FontWeight.SemiBold else FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (notification.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = notification.content,
                        color = EvenroColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun Modifier.semanticsUnread(): Modifier = this
