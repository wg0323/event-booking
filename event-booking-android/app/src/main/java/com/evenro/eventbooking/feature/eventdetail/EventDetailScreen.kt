package com.evenro.eventbooking.feature.eventdetail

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.Formatters
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.Avatar
import com.evenro.eventbooking.core.designsystem.component.CoverImage
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroDivider
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroTag
import com.evenro.eventbooking.core.designsystem.component.EvenroTagTone
import com.evenro.eventbooking.core.designsystem.component.HeartButton
import com.evenro.eventbooking.core.designsystem.component.PriceLabel
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.model.EventDetail
import com.evenro.eventbooking.core.model.TicketType

@Composable
fun EventDetailScreen(
    state: EventDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onOrganizerClick: (String) -> Unit,
    onShareClick: () -> Unit,
    onBuyClick: () -> Unit,
    onRetryPrice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        EventDetailUiState.Loading -> EventDetailLoading(onBack = onBack, modifier = modifier)
        is EventDetailUiState.Error -> Column(
            modifier = modifier.fillMaxSize().background(EvenroColors.Bg).statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EvenroIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.detail_title),
                    style = EvenroType.SectionTitle,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
        }
        is EventDetailUiState.Content -> EventDetailContent(
            state = state,
            onBack = onBack,
            onToggleSubscribe = onToggleSubscribe,
            onOrganizerClick = onOrganizerClick,
            onShareClick = onShareClick,
            onBuyClick = onBuyClick,
            onRetryPrice = onRetryPrice,
            modifier = modifier,
        )
    }
}

@Composable
private fun EventDetailLoading(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(EvenroColors.InkSoft),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                EvenroIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    style = EvenroIconButtonStyle.Glass,
                )
            }
        }
        SkeletonList(itemCount = 3)
    }
}

@Composable
private fun EventDetailContent(
    state: EventDetailUiState.Content,
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onOrganizerClick: (String) -> Unit,
    onShareClick: () -> Unit,
    onBuyClick: () -> Unit,
    onRetryPrice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val detail = state.detail
    val summary = detail.summary
    val isCancelled = summary.isCancelled
    val isEnded = summary.isEnded && !isCancelled
    val isPast = summary.isPast
    val organizerName = detail.organizer.name.ifBlank {
        summary.organizerName?.takeIf { it.isNotBlank() } ?: ""
    }
    val price = Formatters.pricePresentation(
        priceAvailable = summary.priceAvailable,
        priceMin = summary.priceMin,
        priceMax = summary.priceMax,
        currency = summary.currency,
    )
    Box(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(288.dp)
                        .background(EvenroColors.InkSoft),
                ) {
                    CoverImage(
                        url = state.heroImageUrl,
                        fallbackRes = EventCategory.imageResOf(summary.categoryCode),
                        contentDescription = stringResource(R.string.cd_cover_of, summary.title),
                        modifier = Modifier.matchParentSize(),
                        shape = RectangleShape,
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x75101218), Color(0x14101218), Color(0x61101218)),
                                ),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        EvenroIconButton(
                            iconRes = R.drawable.ic_arrow_back,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            style = EvenroIconButtonStyle.Glass,
                            tint = EvenroColors.Ink,
                            buttonSize = 40.dp,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EvenroIconButton(
                                iconRes = R.drawable.ic_share,
                                contentDescription = stringResource(R.string.cd_share),
                                onClick = onShareClick,
                                style = EvenroIconButtonStyle.Glass,
                                tint = EvenroColors.Ink,
                                buttonSize = 40.dp,
                            )
                            if (!isPast) {
                                HeartButton(
                                    active = state.subscription.subscribed,
                                    onClick = onToggleSubscribe,
                                    buttonSize = 40.dp,
                                    glass = true,
                                    enabled = !state.isTogglingSubscription,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 26.dp)
                            .clip(CircleShape)
                            .background(EvenroColors.Glass)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            painter = painterResource(EventCategory.iconResOf(summary.categoryCode)),
                            contentDescription = null,
                            tint = EvenroColors.Primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(EventCategory.labelResOf(summary.categoryCode)),
                            color = EvenroColors.Ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            item(key = "body", contentType = "body") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(EvenroColors.Bg)
                        .padding(horizontal = 16.dp)
                        .padding(top = 18.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text(
                            text = summary.title,
                            color = EvenroColors.Ink,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (price != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                PriceLabel(price = price, amountSize = 19)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.detail_price_includes_fee),
                                    style = EvenroType.Hint,
                                )
                            }
                        }
                    }
                    if (!summary.priceAvailable) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            onClick = onRetryPrice,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = EvenroColors.WarningWash,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info),
                                    contentDescription = null,
                                    tint = EvenroColors.Warning,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.detail_price_unavailable),
                                    color = EvenroColors.Warning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    if (isCancelled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(EvenroColors.DangerWash)
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_event_busy_fill),
                                contentDescription = null,
                                tint = EvenroColors.Danger,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.detail_cancelled_banner),
                                    color = EvenroColors.Danger,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                )
                                if (!detail.cancelReason.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.detail_cancel_reason, detail.cancelReason),
                                        color = EvenroColors.Danger,
                                        fontSize = 11.sp,
                                        lineHeight = 17.sp,
                                    )
                                }
                            }
                        }
                    } else if (isEnded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(EvenroColors.BgAlt)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_event_busy_fill),
                                contentDescription = null,
                                tint = EvenroColors.TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.detail_ended_banner),
                                color = EvenroColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetaPill(
                            iconRes = R.drawable.ic_schedule,
                            text = Formatters.formatDetailTime(summary.startTime, summary.endTime),
                            modifier = Modifier.weight(1f),
                        )
                        MetaPill(
                            iconRes = R.drawable.ic_place,
                            text = summary.venueDisplay(null),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        onClick = { if (detail.organizer.id.isNotBlank()) onOrganizerClick(detail.organizer.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = EvenroColors.Surface,
                        border = BorderStroke(1.dp, EvenroColors.Line),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val displayOrganizer = organizerName.ifBlank { stringResource(R.string.organizer_default_name) }
                            Avatar(
                                url = detail.organizer.avatarUrl,
                                fallbackRes = R.drawable.avatar_organizer,
                                size = 44.dp,
                                contentDescription = stringResource(R.string.organizer_cd_avatar, displayOrganizer),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayOrganizer,
                                    color = EvenroColors.Ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = detail.organizer.bio?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.detail_organizer_default_meta),
                                    style = EvenroType.Hint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = stringResource(R.string.detail_cd_organizer, displayOrganizer),
                                tint = EvenroColors.TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (state.subscription.subscribed && !isPast) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(EvenroColors.PrimaryWash)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(EvenroColors.PrimarySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_notifications),
                                    contentDescription = null,
                                    tint = EvenroColors.Primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.detail_subscribed_tip_title),
                                    color = EvenroColors.Ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.detail_subscribed_tip_desc),
                                    style = EvenroType.Hint,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    DescriptionSection(description = detail.description)
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = stringResource(R.string.detail_tickets_title),
                        style = EvenroType.SectionTitle,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.ticketTypes.isEmpty()) {
                        Text(
                            text = stringResource(R.string.detail_no_tickets),
                            style = EvenroType.BodySmall,
                            color = EvenroColors.TextMuted,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.ticketTypes.forEach { ticket ->
                                TicketTypeCard(ticket = ticket)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(EvenroColors.Surface)
                .navigationBarsPadding(),
        ) {
            EvenroDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val buyText = when {
                    isCancelled -> stringResource(R.string.detail_buy_cancelled)
                    isEnded || isPast -> stringResource(R.string.detail_buy_ended)
                    else -> stringResource(R.string.detail_buy)
                }
                EvenroButton(
                    text = buyText,
                    onClick = onBuyClick,
                    style = EvenroButtonStyle.Dark,
                    enabled = !isPast,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetaPill(
    iconRes: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(EvenroColors.Surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = EvenroColors.Primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            color = EvenroColors.Ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DescriptionSection(description: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val canExpand = description.length > 90 || description.count { it == '\n' } >= 3
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.detail_intro_title),
            style = EvenroType.SectionTitle,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description.ifBlank { stringResource(R.string.detail_no_description) },
            color = EvenroColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 22.sp,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (canExpand) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.detail_collapse else R.string.detail_expand),
                    color = EvenroColors.Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = stringResource(
                        if (expanded) R.string.cd_collapse else R.string.cd_expand,
                    ),
                    tint = EvenroColors.Primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun TicketTypeCard(ticket: TicketType) {
    val onSale = ticket.saleStatus.equals("ON_SALE", ignoreCase = true)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ticket.name,
                        color = EvenroColors.Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TicketSaleTag(saleStatus = ticket.saleStatus)
                }
                if (!ticket.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ticket.description,
                        style = EvenroType.Hint,
                        color = EvenroColors.TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (ticket.maxPerOrder > ticket.minPerOrder) {
                        stringResource(R.string.detail_ticket_limit, ticket.minPerOrder, ticket.maxPerOrder)
                    } else {
                        stringResource(R.string.detail_ticket_limit_min, ticket.minPerOrder)
                    },
                    style = EvenroType.Hint,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = Formatters.formatTicketPrice(ticket.priceAmount, ticket.currency),
                color = if (onSale) EvenroColors.Primary else EvenroColors.TextMuted,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TicketSaleTag(saleStatus: String) {
    val (labelRes, tone) = when (saleStatus.uppercase()) {
        "ON_SALE" -> R.string.detail_ticket_sale_on_sale to EvenroTagTone.Soft
        "NOT_ON_SALE" -> R.string.detail_ticket_sale_not_on_sale to EvenroTagTone.Neutral
        "SOLD_OUT" -> R.string.detail_ticket_sale_sold_out to EvenroTagTone.Warning
        "ENDED" -> R.string.detail_ticket_sale_ended to EvenroTagTone.Neutral
        else -> R.string.detail_ticket_sale_inactive to EvenroTagTone.Neutral
    }
    EvenroTag(text = stringResource(labelRes), tone = tone)
}
