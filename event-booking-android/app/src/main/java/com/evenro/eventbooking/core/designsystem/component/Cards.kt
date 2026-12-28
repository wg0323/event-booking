package com.evenro.eventbooking.core.designsystem.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.Formatters
import com.evenro.eventbooking.core.common.PricePresentation
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.model.EventSummary
import java.time.Instant

@Composable
fun PriceLabel(
    price: PricePresentation,
    modifier: Modifier = Modifier,
    amountSize: Int = 16,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = price.amount,
            color = EvenroColors.Ink,
            fontSize = amountSize.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        if (price.suffix != null) {
            Text(
                text = " ${price.suffix}",
                color = EvenroColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 2.dp),
                maxLines = 1,
            )
        }
    }
}

/** 首页热门活动横滑卡片。 */
@Composable
fun EventCard(
    event: EventSummary,
    tagText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBuyClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    now: Instant = Instant.now(),
) {
    val price = if (event.isPast) null else Formatters.pricePresentation(event.priceAvailable, event.priceMin, event.priceMax, event.currency)
    val timeText = Formatters.formatEventTime(event.startTime, event.endTime, now)
    Column(
        modifier = modifier
            .width(252.dp)
            .shadow(8.dp, EvenroShapes.Card, clip = false)
            .clip(EvenroShapes.Card)
            .background(EvenroColors.Surface),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            CoverImage(
                url = event.coverUrl,
                fallbackRes = EventCategory.imageResOf(event.categoryCode),
                contentDescription = stringResource(R.string.cd_cover_of, event.title),
                modifier = Modifier.matchParentSize(),
                shape = RectangleShape,
            )
            if (!tagText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(EvenroColors.Glass)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(text = tagText, color = EvenroColors.Ink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (trailingAction != null) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    trailingAction()
                }
            }
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = event.title,
                style = EvenroType.CardTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            MetaItem(iconRes = R.drawable.ic_calendar_month, text = timeText)
            Spacer(modifier = Modifier.height(2.dp))
            MetaItem(iconRes = R.drawable.ic_location_on, text = event.venueDisplay(null))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (price != null) {
                    PriceLabel(price = price)
                } else {
                    Text(
                        text = stringResource(if (event.isCancelled) R.string.events_cancelled else R.string.events_ended),
                        style = EvenroType.BodySmall,
                        color = EvenroColors.TextMuted,
                    )
                }
                if (onBuyClick != null && !event.isPast) {
                    EvenroButton(
                        text = stringResource(R.string.detail_buy),
                        onClick = onBuyClick,
                        style = EvenroButtonStyle.Dark,
                        compact = true,
                    )
                }
            }
        }
    }
}

/**
 * 列表活动行：用于首页近期热门、活动列表、搜索、主办方活动列表。
 * [subscribed] 为 null 时不展示心形与购票按钮（往期或只读场景）。
 */
@Composable
fun EventRow(
    event: EventSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subscribed: Boolean? = null,
    onToggleSubscribe: (() -> Unit)? = null,
    forcePastStyle: Boolean = false,
    now: Instant = Instant.now(),
) {
    val past = forcePastStyle || event.isPast
    val price = if (past) null else Formatters.pricePresentation(event.priceAvailable, event.priceMin, event.priceMax, event.currency)
    val timeText = Formatters.formatEventTime(event.startTime, event.endTime, now)
    SurfaceCard(onClick = onClick, modifier = modifier) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                url = event.coverUrl,
                fallbackRes = EventCategory.imageResOf(event.categoryCode),
                contentDescription = stringResource(R.string.cd_cover_of, event.title),
                modifier = Modifier.size(76.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = EvenroType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                MetaItem(iconRes = R.drawable.ic_calendar_month, text = timeText)
                Spacer(modifier = Modifier.height(2.dp))
                MetaItem(iconRes = R.drawable.ic_location_on, text = event.venueDisplay(null))
                Spacer(modifier = Modifier.height(6.dp))
                when {
                    past -> Text(
                        text = stringResource(if (event.isCancelled) R.string.events_cancelled else R.string.events_ended),
                        color = EvenroColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    price != null -> PriceLabel(price = price, amountSize = 14)
                    else -> Text(
                        text = stringResource(R.string.detail_price_unavailable),
                        style = EvenroType.Hint,
                    )
                }
            }
            if (!past && subscribed != null && onToggleSubscribe != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    HeartButton(
                        active = subscribed,
                        onClick = onToggleSubscribe,
                        buttonSize = 30.dp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    EvenroButton(
                        text = stringResource(R.string.detail_buy),
                        onClick = onClick,
                        style = EvenroButtonStyle.Dark,
                        compact = true,
                    )
                }
            } else if (past) {
                Spacer(modifier = Modifier.width(6.dp))
                EvenroTag(
                    text = stringResource(if (event.isCancelled) R.string.events_cancelled else R.string.events_ended),
                    tone = EvenroTagTone.Neutral,
                )
            }
        }
    }
}

/** 带边框的白色卡片容器（统一圆角 16 + 1dp 描边）。 */
@Composable
fun SurfaceCard(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = EvenroShapes.Card,
    color: Color = EvenroColors.Surface,
    border: BorderStroke? = BorderStroke(1.dp, EvenroColors.Line),
    content: @Composable () -> Unit,
) {
    if (onClick != null) {
        androidx.compose.material3.Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            border = border,
        ) {
            content()
        }
    } else {
        androidx.compose.material3.Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            border = border,
        ) {
            content()
        }
    }
}
