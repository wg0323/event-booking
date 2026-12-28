package com.evenro.eventbooking.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

/** 网络封面图：加载中/失败/无地址统一回落到设计稿本地素材，不出现空白或文字占位。 */
@Composable
fun CoverImage(
    url: String?,
    @DrawableRes fallbackRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = EvenroShapes.Card,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val clipped = modifier.clip(shape)
    if (url.isNullOrBlank()) {
        androidx.compose.foundation.Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            modifier = clipped,
            contentScale = contentScale,
        )
    } else {
        val context = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
            contentDescription = contentDescription,
            modifier = clipped,
            contentScale = contentScale,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            fallback = painterResource(fallbackRes),
        )
    }
}

@Composable
fun Avatar(
    url: String?,
    @DrawableRes fallbackRes: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    borderWidth: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, EvenroColors.PrimarySoft, CircleShape)
                } else {
                    Modifier
                },
            ),
    ) {
        CoverImage(
            url = url,
            fallbackRes = fallbackRes,
            contentDescription = contentDescription,
            modifier = Modifier.matchParentSize(),
            shape = CircleShape,
        )
    }
}

/** 图标 + 文案的元信息行（时间、地点等）。 */
@Composable
fun MetaItem(
    @DrawableRes iconRes: Int,
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = EvenroColors.TextMuted,
            modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = text,
            style = EvenroType.Meta,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

enum class EvenroTagTone { Soft, Neutral, Danger, Success, Warning }

@Composable
fun EvenroTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: EvenroTagTone = EvenroTagTone.Soft,
    @DrawableRes iconRes: Int? = null,
) {
    val (bg, fg) = when (tone) {
        EvenroTagTone.Soft -> EvenroColors.PrimaryWash to EvenroColors.Primary
        EvenroTagTone.Neutral -> EvenroColors.BgAlt to EvenroColors.TextSecondary
        EvenroTagTone.Danger -> EvenroColors.DangerWash to EvenroColors.Danger
        EvenroTagTone.Success -> EvenroColors.SuccessWash to EvenroColors.Success
        EvenroTagTone.Warning -> EvenroColors.WarningWash to EvenroColors.Warning
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(text = text, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
