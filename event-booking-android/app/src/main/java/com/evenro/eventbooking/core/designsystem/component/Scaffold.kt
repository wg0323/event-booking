package com.evenro.eventbooking.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 顶部应用栏：返回 + 标题 + 右侧操作。 */
@Composable
fun EvenroAppBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(EvenroColors.Surface)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            EvenroIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
        } else {
            Box(modifier = Modifier.size(8.dp))
        }
        Text(
            text = title,
            style = EvenroType.SectionTitle,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = actions,
        )
    }
}

enum class BottomTab { Home, Profile }

/** 底部固定四栏：首页 / 日历 / 附近 / 我的；日历与附近阶段 1 置灰且不可点击。 */
@Composable
fun EvenroBottomNav(
    activeTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().background(EvenroColors.Surface)) {
        HorizontalDivider(color = EvenroColors.Line, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavItem(
                iconRes = if (activeTab == BottomTab.Home) R.drawable.ic_home_fill else R.drawable.ic_home,
                label = stringResource(R.string.bottom_nav_home),
                selected = activeTab == BottomTab.Home,
                enabled = true,
                onClick = { onTabClick(BottomTab.Home) },
            )
            BottomNavItem(
                iconRes = R.drawable.ic_calendar_month,
                label = stringResource(R.string.bottom_nav_calendar),
                selected = false,
                enabled = false,
                disabledDescription = stringResource(R.string.bottom_nav_calendar_disabled),
                onClick = {},
            )
            BottomNavItem(
                iconRes = R.drawable.ic_location_on,
                label = stringResource(R.string.bottom_nav_nearby),
                selected = false,
                enabled = false,
                disabledDescription = stringResource(R.string.bottom_nav_nearby_disabled),
                onClick = {},
            )
            BottomNavItem(
                iconRes = if (activeTab == BottomTab.Profile) R.drawable.ic_person_fill else R.drawable.ic_person,
                label = stringResource(R.string.bottom_nav_profile),
                selected = activeTab == BottomTab.Profile,
                enabled = true,
                onClick = { onTabClick(BottomTab.Profile) },
            )
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    @DrawableRes iconRes: Int,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    disabledDescription: String? = null,
) {
    val color = when {
        !enabled -> EvenroColors.TextMuted.copy(alpha = 0.45f)
        selected -> EvenroColors.Primary
        else -> EvenroColors.TextSecondary
    }
    val itemModifier = if (enabled) {
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .then(Modifier)
    } else {
        Modifier
            .weight(1f)
            .semantics { if (disabledDescription != null) contentDescription = disabledDescription }
    }
    if (enabled) {
        androidx.compose.material3.Surface(
            onClick = onClick,
            modifier = itemModifier,
            color = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = color,
        ) {
            BottomNavItemContent(iconRes = iconRes, label = label, selected = selected, color = color)
        }
    } else {
        Box(modifier = itemModifier, contentAlignment = Alignment.Center) {
            BottomNavItemContent(iconRes = iconRes, label = label, selected = false, color = color)
        }
    }
}

@Composable
private fun BottomNavItemContent(
    @DrawableRes iconRes: Int,
    label: String,
    selected: Boolean,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(
        modifier = Modifier.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(23.dp),
        )
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

/** 一次性消息提示控制器：Route 持有，ViewModel 事件触发 show；支持撤销类操作按钮。 */
class MessageController(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    fun show(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            val result = hostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                withDismissAction = false,
                duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }
}

@Composable
fun rememberMessageController(): MessageController {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    return remember(hostState, scope) { MessageController(hostState, scope) }
}

@Composable
fun EvenroMessageHost(
    controller: MessageController,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = controller.hostState,
        modifier = modifier,
    ) { data ->
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(EvenroColors.Ink)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                color = EvenroColors.Surface,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.weight(1f, fill = false),
            )
            val actionLabel = data.visuals.actionLabel
            if (actionLabel != null) {
                Text(
                    text = actionLabel,
                    color = EvenroColors.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .padding(start = 14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { data.performAction() }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** 状态栏占位（仅用于深色沉浸头部，由系统 Insets 提供高度）。 */
@Composable
fun StatusBarSpacer(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().statusBarsPadding())
}

@Composable
fun EvenroDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, color = EvenroColors.Line, thickness = 1.dp)
}

/** 全屏页面根容器默认内边距半屏。 */
val ScreenHorizontalPadding = 16.dp
val EvenroSheetShape = EvenroShapes.Sheet
