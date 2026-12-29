package com.evenro.eventbooking.feature.order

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.CoverImage
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.LoadingStateView
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.TicketType

@Composable
fun BuyTicketScreen(
    state: BuyTicketUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTicketType: (String) -> Unit,
    onChangeQuantity: (Int) -> Unit,
    onVoucherCodeChange: (String) -> Unit,
    onValidateVoucher: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(title = stringResource(R.string.buy_title), onBack = onBack)
        when (state) {
            BuyTicketUiState.Loading -> LoadingStateView(label = stringResource(R.string.state_loading))
            is BuyTicketUiState.Error -> ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
            is BuyTicketUiState.Content -> BuyTicketContent(
                state = state,
                onSelectTicketType = onSelectTicketType,
                onChangeQuantity = onChangeQuantity,
                onVoucherCodeChange = onVoucherCodeChange,
                onValidateVoucher = onValidateVoucher,
                onSubmit = onSubmit,
            )
        }
    }
}

@Composable
private fun BuyTicketContent(
    state: BuyTicketUiState.Content,
    onSelectTicketType: (String) -> Unit,
    onChangeQuantity: (Int) -> Unit,
    onVoucherCodeChange: (String) -> Unit,
    onValidateVoucher: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EvenroColors.Surface,
                border = BorderStroke(1.dp, EvenroColors.Line),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(
                        url = state.coverUrl,
                        fallbackRes = R.drawable.event_music_festival,
                        contentDescription = null,
                        modifier = Modifier.width(86.dp).height(64.dp),
                        shape = RoundedCornerShape(10.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = EvenroType.SectionTitle,
                            fontSize = 16.sp,
                            color = EvenroColors.Ink,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = listOfNotNull(state.venueName, state.startTime).joinToString(" · "),
                            style = EvenroType.BodySmall,
                            color = EvenroColors.TextSecondary,
                        )
                    }
                }
            }

            Text(text = stringResource(R.string.buy_title), style = EvenroType.SectionTitle, color = EvenroColors.Ink)
            if (state.ticketTypes.isEmpty()) {
                Text(
                    text = stringResource(R.string.order_ticket_empty),
                    style = EvenroType.Body,
                    color = EvenroColors.TextSecondary,
                )
            }
            state.ticketTypes.forEach { type ->
                TicketTypeCard(
                    type = type,
                    selected = type.id == state.selectedTicketTypeId,
                    onClick = { onSelectTicketType(type.id) },
                )
            }

            state.selectedTicketType?.let { selected ->
                QuantityRow(
                    quantity = state.quantity,
                    maxHint = selected.remainingStock,
                    onChange = onChangeQuantity,
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EvenroColors.Surface,
                border = BorderStroke(1.dp, EvenroColors.Line),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.voucherCode,
                            onValueChange = onVoucherCodeChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text(stringResource(R.string.buy_voucher_hint)) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        EvenroButton(
                            text = stringResource(R.string.buy_voucher_apply),
                            onClick = onValidateVoucher,
                            style = EvenroButtonStyle.Ghost,
                            compact = true,
                        )
                    }
                    val check = state.voucherCheck
                    if (check != null && check.valid) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.buy_voucher_ok, check.discountAmount ?: "0.00"),
                            color = Color(0xFF1B7F4B),
                            style = EvenroType.BodySmall,
                        )
                    }
                }
            }
        }

        Surface(color = EvenroColors.Surface, shadowElevation = 8.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.buy_total, state.totalAmount),
                        style = EvenroType.BodySmall,
                        color = EvenroColors.TextSecondary,
                    )
                    Text(
                        text = stringResource(R.string.buy_payable, state.payableAmount),
                        style = EvenroType.SectionTitle,
                        color = EvenroColors.Primary,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                EvenroButton(
                    text = if (state.submitting) {
                        stringResource(R.string.buy_creating)
                    } else {
                        stringResource(R.string.buy_confirm)
                    },
                    onClick = onSubmit,
                    enabled = state.selectedTicketType?.saleStatus == "ON_SALE" && !state.submitting,
                    loading = state.submitting,
                )
            }
        }
    }
}

@Composable
private fun TicketTypeCard(type: TicketType, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) EvenroColors.PrimaryWash else EvenroColors.Surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) EvenroColors.Primary else EvenroColors.Line,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = type.name,
                    style = EvenroType.SectionTitle,
                    fontSize = 15.sp,
                    color = EvenroColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "¥${type.priceAmount ?: "0.00"}",
                    style = EvenroType.SectionTitle,
                    fontSize = 16.sp,
                    color = EvenroColors.Primary,
                )
            }
            if (!type.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = type.description, style = EvenroType.BodySmall, color = EvenroColors.TextSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            val statusText = when (type.saleStatus) {
                "ON_SALE" -> type.remainingStock?.let { stringResource(R.string.buy_remaining, it) }
                    ?: stringResource(R.string.buy_remaining, 0)
                "SOLD_OUT" -> stringResource(R.string.buy_sold_out)
                "NOT_ON_SALE" -> stringResource(R.string.buy_not_on_sale)
                else -> stringResource(R.string.buy_ended)
            }
            Text(
                text = statusText,
                style = EvenroType.Hint,
                color = if (type.saleStatus == "ON_SALE") EvenroColors.TextSecondary else EvenroColors.Danger,
            )
        }
    }
}

@Composable
private fun QuantityRow(quantity: Int, maxHint: Int?, onChange: (Int) -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.buy_quantity),
                    style = EvenroType.Body,
                    color = EvenroColors.Ink,
                    fontWeight = FontWeight.Bold,
                )
                if (maxHint != null) {
                    Text(
                        text = stringResource(R.string.buy_remaining, maxHint),
                        style = EvenroType.Hint,
                        color = EvenroColors.TextSecondary,
                    )
                }
            }
            EvenroButton(
                text = "−",
                onClick = { onChange(-1) },
                style = EvenroButtonStyle.Ghost,
                enabled = quantity > 1,
                compact = true,
            )
            Text(
                text = quantity.toString(),
                modifier = Modifier.padding(horizontal = 14.dp),
                style = EvenroType.SectionTitle,
                color = EvenroColors.Ink,
            )
            EvenroButton(
                text = "+",
                onClick = { onChange(1) },
                style = EvenroButtonStyle.Ghost,
                compact = true,
            )
        }
    }
}
