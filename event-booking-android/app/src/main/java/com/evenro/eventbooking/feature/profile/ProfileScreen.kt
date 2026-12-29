package com.evenro.eventbooking.feature.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.evenro.eventbooking.core.designsystem.component.BottomTab
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroBottomNav
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButtonStyle
import com.evenro.eventbooking.core.designsystem.component.LoadingStateView
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.model.UserProfile

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onLoginClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOrdersClick: (String) -> Unit,
    onEditClick: () -> Unit,
    onRetry: () -> Unit,
    onConfirmLogout: () -> Unit,
    onTabClick: (BottomTab) -> Unit,
    onTip: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg).statusBarsPadding()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            when (state) {
                ProfileUiState.Loading -> LoadingStateView(label = stringResource(R.string.state_loading))
                is ProfileUiState.Error -> ErrorStateView(
                    title = stringResource(R.string.error_load_failed),
                    description = state.message.asString(),
                    onRetry = onRetry,
                )
                is ProfileUiState.Content -> ProfileContent(
                    state = state,
                    onLoginClick = onLoginClick,
                    onSubscriptionsClick = onSubscriptionsClick,
                    onNotificationsClick = onNotificationsClick,
                    onOrdersClick = onOrdersClick,
                    onEditClick = onEditClick,
                    onLogoutClick = { showLogoutDialog = true },
                    onTip = onTip,
                )
            }
        }
        EvenroBottomNav(
            activeTab = BottomTab.Profile,
            onTabClick = onTabClick,
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = EvenroColors.Surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(R.string.profile_logout_confirm_title),
                    color = EvenroColors.Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.profile_logout_confirm_desc),
                    style = EvenroType.Body,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onConfirmLogout()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_logout),
                        color = EvenroColors.Danger,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = EvenroColors.TextSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}

@Composable
private fun ProfileContent(
    state: ProfileUiState.Content,
    onLoginClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOrdersClick: (String) -> Unit,
    onEditClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onTip: (Int) -> Unit,
) {
    val user = state.user
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.profile_guest_name)
            Avatar(
                url = user?.avatarUrl,
                fallbackRes = R.drawable.avatar_user,
                size = 64.dp,
                contentDescription = stringResource(R.string.cd_avatar),
                borderWidth = 3.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    color = EvenroColors.Ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = profileHeadline(user = user, isLoggedIn = state.isLoggedIn),
                    style = EvenroType.BodySmall,
                    color = EvenroColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.isLoggedIn) {
                EvenroIconButton(
                    iconRes = R.drawable.ic_edit,
                    contentDescription = stringResource(R.string.profile_edit_cd),
                    onClick = onEditClick,
                    style = EvenroIconButtonStyle.Bordered,
                    buttonSize = 38.dp,
                    iconSize = 18.dp,
                )
            }
        }

        if (!state.isLoggedIn) {
            Surface(
                onClick = onLoginClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = EvenroColors.PrimaryWash,
                border = BorderStroke(1.dp, EvenroColors.PrimarySoft),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_login_now),
                            color = EvenroColors.Primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.profile_login_required_hint),
                            style = EvenroType.Hint,
                            color = EvenroColors.TextSecondary,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = EvenroColors.Primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileStat(
                    value = if (state.isLoggedIn) state.eventSubscriptionCount.toString() else "—",
                    label = stringResource(R.string.profile_stat_events),
                    modifier = Modifier.weight(1f),
                )
                ProfileStat(
                    value = if (state.isLoggedIn) state.organizerSubscriptionCount.toString() else "—",
                    label = stringResource(R.string.profile_stat_org),
                    modifier = Modifier.weight(1f),
                )
                ProfileStat(
                    value = if (state.isLoggedIn) state.unreadCount.toString() else "—",
                    label = stringResource(R.string.profile_stat_unread),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                MenuRow(
                    iconRes = R.drawable.ic_notifications,
                    text = stringResource(R.string.profile_menu_subscriptions),
                    note = if (state.isLoggedIn) {
                        stringResource(
                            R.string.profile_menu_subscriptions_note,
                            state.eventSubscriptionCount + state.organizerSubscriptionCount,
                        )
                    } else {
                        null
                    },
                    onClick = onSubscriptionsClick,
                )
                MenuDivider()
                MenuRow(
                    iconRes = R.drawable.ic_campaign,
                    text = stringResource(R.string.profile_menu_notifications),
                    note = when {
                        !state.isLoggedIn -> null
                        state.unreadCount > 0 -> stringResource(R.string.profile_menu_notifications_note, state.unreadCount)
                        else -> stringResource(R.string.profile_menu_notifications_none)
                    },
                    onClick = onNotificationsClick,
                )
                MenuDivider()
                MenuRow(
                    iconRes = R.drawable.ic_receipt_long,
                    text = stringResource(R.string.profile_menu_orders),
                    note = stringResource(R.string.profile_menu_orders_note),
                    onClick = { onOrdersClick("orders") },
                )
                MenuDivider()
                MenuRow(
                    iconRes = R.drawable.ic_confirmation_number,
                    text = stringResource(R.string.profile_menu_tickets),
                    note = stringResource(R.string.profile_menu_tickets_note),
                    onClick = { onOrdersClick("tickets") },
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                MenuRow(
                    iconRes = R.drawable.ic_edit,
                    text = stringResource(R.string.profile_menu_edit),
                    note = null,
                    onClick = if (state.isLoggedIn) onEditClick else onLoginClick,
                )
                MenuDivider()
                MenuRow(
                    iconRes = R.drawable.ic_bar_chart,
                    text = stringResource(R.string.profile_menu_organizer),
                    note = stringResource(R.string.profile_menu_organizer_note),
                    onClick = { onTip(R.string.msg_stage1_organizer_center) },
                )
                MenuDivider()
                MenuRow(
                    iconRes = R.drawable.ic_settings,
                    text = stringResource(R.string.profile_menu_settings),
                    note = stringResource(R.string.profile_menu_settings_note),
                    onClick = { onTip(R.string.msg_stage3_settings) },
                )
                if (state.isLoggedIn) {
                    MenuDivider()
                    MenuRow(
                        iconRes = R.drawable.ic_logout,
                        text = stringResource(R.string.profile_menu_logout),
                        note = null,
                        danger = true,
                        onClick = onLogoutClick,
                    )
                }
            }
        }

        Text(
            text = stringResource(if (state.isLoggedIn) R.string.profile_guest_hint else R.string.profile_guest_hint),
            style = EvenroType.Hint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun profileHeadline(user: UserProfile?, isLoggedIn: Boolean): String {
    if (!isLoggedIn) return stringResource(R.string.profile_guest_desc)
    val cityName = user?.cityName?.takeIf { it.isNotBlank() }
        ?: user?.cityCode?.let { code ->
            com.evenro.eventbooking.core.model.CatalogOptions.findCity(code)?.let { stringResource(it.nameRes) }
        }
        ?: stringResource(R.string.profile_city_unknown)
    val interests = user?.interests.orEmpty().mapNotNull { code ->
        EventCategory.fromCode(code)?.let { stringResource(it.labelRes) }
    }
    return if (interests.isEmpty()) {
        cityName
    } else {
        cityName + stringResource(R.string.profile_meta_separator) +
            stringResource(R.string.profile_interests_prefix, interests.joinToString(stringResource(R.string.profile_interests_join)))
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = EvenroColors.Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = EvenroType.Hint)
    }
}

@Composable
private fun MenuRow(
    @DrawableRes iconRes: Int,
    text: String,
    note: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (danger) EvenroColors.DangerWash else EvenroColors.PrimaryWash),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (danger) EvenroColors.Danger else EvenroColors.Primary,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = if (danger) EvenroColors.Danger else EvenroColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (!note.isNullOrBlank()) {
            Text(
                text = note,
                color = EvenroColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(2.dp))
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = EvenroColors.TextMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun MenuDivider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(EvenroColors.Line))
}
