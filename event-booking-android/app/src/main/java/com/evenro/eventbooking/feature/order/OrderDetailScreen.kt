package com.evenro.eventbooking.feature.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.QrCode
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.LoadingStateView
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.Order
import com.evenro.eventbooking.core.model.Ticket
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrderDetailScreen(
    state: OrderDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onPayNow: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(title = stringResource(R.string.order_detail_title), onBack = onBack)
        when (state) {
            OrderDetailUiState.Loading -> LoadingStateView(label = stringResource(R.string.state_loading))
            is OrderDetailUiState.Error -> ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
            is OrderDetailUiState.Content -> OrderDetailContent(state, onCancel, onPayNow)
        }
    }
}

@Composable
private fun OrderDetailContent(
    state: OrderDetailUiState.Content,
    onCancel: () -> Unit,
    onPayNow: () -> Unit,
) {
    val order = state.order
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = EvenroColors.Surface,
            border = BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = order.eventTitle ?: stringResource(R.string.order_detail_title),
                        style = EvenroType.SectionTitle,
                        color = EvenroColors.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    StatusBadge(order.orderStatus)
                }
                Text(
                    text = listOfNotNull(order.venueName, order.startTime).joinToString(" · "),
                    style = EvenroType.BodySmall,
                    color = EvenroColors.TextSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                order.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${item.ticketTypeName ?: "票档"} × ${item.quantity}",
                            style = EvenroType.Body,
                            color = EvenroColors.Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "¥${item.subtotalAmount ?: "0.00"}",
                            style = EvenroType.Body,
                            color = EvenroColors.Ink,
                        )
                    }
                }
                HorizontalDivider()
                AmountRow("票面总额", order.totalAmount ?: "0.00")
                if ((order.discountAmount ?: "0.00").toBigDecimalOrNull()?.signum() == 1) {
                    AmountRow("优惠", "-¥${order.discountAmount}")
                }
                AmountRow("应付金额", order.payableAmount ?: "0.00", highlight = true)
                if (order.isPaid || order.isRefunded) {
                    AmountRow("实付金额", order.paidAmount ?: "0.00")
                }
                if (order.isClosed && order.closeReason != null) {
                    Text(
                        text = "关闭原因：${closeReasonText(order.closeReason)}",
                        style = EvenroType.BodySmall,
                        color = EvenroColors.Danger,
                    )
                }
                Text(
                    text = "${stringResource(R.string.order_no_label)}：${order.orderNo}",
                    style = EvenroType.Hint,
                    color = EvenroColors.TextSecondary,
                )
            }
        }

        if (order.orderStatus == "PENDING_PAYMENT" && order.canPay) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EvenroButton(
                    text = stringResource(R.string.order_cancel),
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    style = EvenroButtonStyle.Ghost,
                    enabled = !state.busy,
                )
                EvenroButton(
                    text = stringResource(R.string.order_pay_now),
                    onClick = onPayNow,
                    modifier = Modifier.weight(1f),
                    loading = state.busy,
                )
            }
        }

        if (order.isPaid || order.isRefunded) {
            Text(
                text = stringResource(R.string.order_tickets_title),
                style = EvenroType.SectionTitle,
                color = EvenroColors.Ink,
            )
            if (state.ticketsLoading || state.tickets.isEmpty()) {
                Text(
                    text = if (state.ticketsLoading) {
                        stringResource(R.string.msg_ticket_waiting)
                    } else {
                        stringResource(R.string.order_ticket_empty)
                    },
                    style = EvenroType.Body,
                    color = EvenroColors.TextSecondary,
                )
            }
            state.tickets.forEach { ticket -> TicketCard(ticket) }
        }
    }
}

@Composable
private fun TicketCard(ticket: Ticket) {
    val refunded = ticket.ticketStatus == "REFUNDED" || ticket.ticketStatus == "VOID"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.ticketTypeName ?: "票券",
                        style = EvenroType.SectionTitle,
                        fontSize = 15.sp,
                        color = EvenroColors.Ink,
                    )
                    Text(
                        text = ticket.ticketNo,
                        style = EvenroType.Hint,
                        color = EvenroColors.TextSecondary,
                    )
                }
                Text(
                    text = when (ticket.ticketStatus) {
                        "VALID" -> stringResource(R.string.order_ticket_valid)
                        "USED" -> stringResource(R.string.order_ticket_used)
                        else -> stringResource(R.string.order_ticket_refunded)
                    },
                    style = EvenroType.BodySmall,
                    color = if (refunded) EvenroColors.Danger else EvenroColors.Primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (refunded) {
                Text(
                    text = stringResource(R.string.order_ticket_refunded),
                    style = EvenroType.SectionTitle,
                    color = EvenroColors.Danger,
                )
            } else {
                val bitmap = remember(ticket.ticketCode) {
                    QrCode.generate(ticket.ticketCode, 420)
                }
                val timeText by produceState(initialValue = currentTimeText()) {
                    while (true) {
                        value = currentTimeText()
                        delay(1000)
                    }
                }
                Box(contentAlignment = Alignment.BottomCenter) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.order_ticket_code),
                            modifier = Modifier.size(210.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x99000000),
                    ) {
                        Text(
                            text = timeText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.order_watermark_tip),
                    style = EvenroType.Hint,
                    color = EvenroColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (textRes, color) = when (status) {
        "PAID" -> R.string.order_status_paid to EvenroColors.Primary
        "CLOSED" -> R.string.order_status_closed to EvenroColors.TextSecondary
        "REFUNDING" -> R.string.order_status_refunding to EvenroColors.Danger
        "REFUNDED" -> R.string.order_status_refunded to EvenroColors.Danger
        else -> R.string.order_status_pending to EvenroColors.Primary
    }
    Surface(shape = RoundedCornerShape(8.dp), color = EvenroColors.PrimaryWash) {
        Text(
            text = stringResource(textRes),
            color = color,
            style = EvenroType.BodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun AmountRow(label: String, amount: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = EvenroType.BodySmall, color = EvenroColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(
            text = "¥$amount",
            style = if (highlight) EvenroType.SectionTitle else EvenroType.Body,
            color = if (highlight) EvenroColors.Primary else EvenroColors.Ink,
        )
    }
}

@Composable
private fun HorizontalDivider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(EvenroColors.Line))
}

private fun closeReasonText(reason: String): String = when (reason) {
    "PAY_TIMEOUT" -> "超时未支付"
    "USER_CANCEL" -> "用户取消"
    "EVENT_CANCELLED" -> "活动取消"
    "STOCK_UNAVAILABLE" -> "余票不足"
    else -> reason
}

private fun currentTimeText(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
