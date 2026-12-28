package com.evenro.eventbooking.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun LoadingStateView(
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = EvenroColors.Primary,
            strokeWidth = 3.dp,
        )
        if (label != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = label, style = EvenroType.BodySmall, color = EvenroColors.TextMuted)
        }
    }
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp),
) {
    Box(modifier = modifier.clip(shape).background(EvenroColors.Skeleton))
}

/** 列表骨架屏（活动 / 订阅 / 通知加载态）。 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    itemCount: Int = 3,
    thumbSize: Dp = 76.dp,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(itemCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(EvenroShapesCard)
                    .background(EvenroColors.Surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBlock(modifier = Modifier.size(thumbSize), shape = RoundedCornerShape(12.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(modifier = Modifier.fillMaxWidth(0.72f).height(13.dp))
                    SkeletonBlock(modifier = Modifier.fillMaxWidth(0.9f).height(10.dp))
                    SkeletonBlock(modifier = Modifier.fillMaxWidth(0.45f).height(10.dp))
                }
            }
        }
    }
}

private val EvenroShapesCard = RoundedCornerShape(16.dp)

@Composable
fun ErrorStateView(
    title: String,
    description: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(EvenroColors.DangerWash),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_wifi_off),
                contentDescription = null,
                tint = EvenroColors.Danger,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(text = title, style = EvenroType.SectionTitle, textAlign = TextAlign.Center)
        if (!description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        EvenroButton(
            text = retryLabel ?: stringResource(R.string.action_reload),
            onClick = onRetry,
            style = EvenroButtonStyle.Dark,
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
    @DrawableRes iconRes: Int? = R.drawable.ic_event_fill,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (illustrationRes != null) {
            Image(
                painter = painterResource(illustrationRes),
                contentDescription = null,
                modifier = Modifier.width(220.dp).height(160.dp),
                contentScale = ContentScale.Fit,
            )
        } else if (iconRes != null) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(EvenroColors.BgAlt),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = EvenroColors.TextMuted,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(text = title, style = EvenroType.SectionTitle, textAlign = TextAlign.Center)
        if (!description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            EvenroButton(text = actionLabel, onClick = onAction, style = EvenroButtonStyle.Dark)
        }
    }
}

enum class AlertTone { Info, Warn, Danger }

@Composable
fun InlineAlert(
    text: String,
    modifier: Modifier = Modifier,
    tone: AlertTone = AlertTone.Info,
    @DrawableRes iconRes: Int = R.drawable.ic_info,
) {
    val (bg, fg) = when (tone) {
        AlertTone.Info -> EvenroColors.PrimaryWash to EvenroColors.TextSecondary
        AlertTone.Warn -> EvenroColors.WarningWash to EvenroColors.Warning
        AlertTone.Danger -> EvenroColors.DangerWash to EvenroColors.Danger
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = fg,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            fontWeight = if (tone == AlertTone.Danger) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

/** 区块标题行：左侧标题，右侧可选文字按钮。 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    @DrawableRes iconRes: Int? = null,
    light: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (light) EvenroColors.Primary else EvenroColors.Primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = title,
                style = EvenroType.SectionTitle,
                color = if (light) EvenroColors.Surface else EvenroColors.Ink,
            )
        }
        if (actionText != null && onAction != null) {
            androidx.compose.material3.Surface(
                onClick = onAction,
                color = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = if (light) EvenroColors.OnDarkMuted else EvenroColors.Primary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = actionText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
