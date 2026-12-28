package com.evenro.eventbooking.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes

enum class EvenroButtonStyle { Primary, Dark, Ghost, Soft }

/** 统一按钮：对应设计稿 .btn-primary / .btn-dark / .btn-ghost / .btn-soft。 */
@Composable
fun EvenroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: EvenroButtonStyle = EvenroButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val container = when (style) {
        EvenroButtonStyle.Primary -> EvenroColors.Primary
        EvenroButtonStyle.Dark -> EvenroColors.Ink
        EvenroButtonStyle.Ghost -> EvenroColors.Surface
        EvenroButtonStyle.Soft -> EvenroColors.PrimarySoft
    }
    val contentColor = when (style) {
        EvenroButtonStyle.Primary, EvenroButtonStyle.Dark -> EvenroColors.Surface
        EvenroButtonStyle.Ghost -> EvenroColors.Ink
        EvenroButtonStyle.Soft -> EvenroColors.Primary
    }
    val border = if (style == EvenroButtonStyle.Ghost) BorderStroke(1.dp, EvenroColors.Line) else null
    val minHeight = if (compact) 32.dp else 46.dp
    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = minHeight),
        shape = if (compact) EvenroShapes.Small else EvenroShapes.Field,
        color = if (enabled) container else container.copy(alpha = 0.45f),
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 4.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = contentColor,
                    strokeWidth = 2.dp,
                )
                Text(text = " ", fontSize = 1.sp)
            } else {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                Text(
                    text = text,
                    fontSize = if (compact) 11.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

enum class EvenroIconButtonStyle { Plain, Bordered, Glass }

@Composable
fun EvenroIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: EvenroIconButtonStyle = EvenroIconButtonStyle.Plain,
    enabled: Boolean = true,
    tint: Color? = null,
    buttonSize: Dp = 40.dp,
    iconSize: Dp = 22.dp,
) {
    val container = when (style) {
        EvenroIconButtonStyle.Plain -> Color.Transparent
        EvenroIconButtonStyle.Bordered -> EvenroColors.Surface
        EvenroIconButtonStyle.Glass -> EvenroColors.Glass
    }
    val border = if (style == EvenroIconButtonStyle.Bordered) BorderStroke(1.dp, EvenroColors.Line) else null
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(buttonSize),
        shape = CircleShape,
        color = container,
        contentColor = tint ?: EvenroColors.Ink,
        border = border,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = (tint ?: EvenroColors.Ink).copy(alpha = if (enabled) 1f else 0.4f),
            )
        }
    }
}

/** 心形订阅按钮：收藏态填充主色，未收藏描边浅色。 */
@Composable
fun HeartButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 34.dp,
    glass: Boolean = false,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(buttonSize),
        shape = CircleShape,
        color = if (glass) EvenroColors.Glass else EvenroColors.Surface,
        border = if (glass) null else BorderStroke(1.dp, EvenroColors.Line),
        shadowElevation = if (glass) 2.dp else 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(if (active) R.drawable.ic_favorite_fill else R.drawable.ic_favorite),
                contentDescription = stringResource(if (active) R.string.cd_subscribed else R.string.cd_subscribe),
                modifier = Modifier.size(buttonSize * 0.55f),
                tint = when {
                    !enabled -> EvenroColors.TextMuted.copy(alpha = 0.4f)
                    active -> EvenroColors.Primary
                    else -> EvenroColors.InkMuted
                },
            )
        }
    }
}

@Composable
fun EvenroTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = Color.Transparent,
        contentColor = if (enabled) EvenroColors.Primary else EvenroColors.TextMuted,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
        )
    }
}
