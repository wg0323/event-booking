package com.evenro.eventbooking.feature.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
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

@Composable
fun OrdersScreen(
    state: OrdersUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenOrder: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(title = stringResource(R.string.profile_menu_orders), onBack = onBack)
        when (state) {
            OrdersUiState.Loading -> LoadingStateView(label = stringResource(R.string.state_loading))
            is OrdersUiState.Error -> ErrorStateView(
                title = stringResource(R.string.error_load_failed),
                description = state.message.asString(),
                onRetry = onRetry,
            )
            is OrdersUiState.Content -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EvenroButton(
                        text = stringResource(R.string.profile_menu_orders),
                        onClick = { onSelectTab("orders") },
                        modifier = Modifier.weight(1f),
                        style = if (state.tab == "orders") EvenroButtonStyle.Primary else EvenroButtonStyle.Ghost,
                        compact = true,
                    )
                    EvenroButton(
                        text = stringResource(R.string.order_tickets_title),
                        onClick = { onSelectTab("tickets") },
                        modifier = Modifier.weight(1f),
                        style = if (state.tab == "tickets") EvenroButtonStyle.Primary else EvenroButtonStyle.Ghost,
                        compact = true,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.tab == "orders") {
                        if (state.orders.isEmpty()) {
                            EmptyTip(stringResource(R.string.order_ticket_empty))
                        }
                        state.orders.forEach { order -> OrderCard(order, onClick = { onOpenOrder(order.id) }) }
                    } else {
                        if (state.tickets.isEmpty()) {
                            EmptyTip(stringResource(R.string.order_ticket_empty))
                        }
                        state.tickets.forEach { ticket -> TicketSummaryCard(ticket) }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyTip(text: String) {
    Text(
        text = text,
        style = EvenroType.Body,
        color = EvenroColors.TextSecondary,
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
    )
}

@Composable
private fun OrderCard(order: Order, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = order.eventTitle ?: stringResource(R.string.order_detail_title),
                    style = EvenroType.SectionTitle,
                    fontSize = 15.sp,
                    color = EvenroColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = orderStatusText(order.orderStatus),
                    style = EvenroType.BodySmall,
                    color = statusColor(order.orderStatus),
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = listOfNotNull(order.venueName, order.startTime).joinToString(" · "),
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${order.itemCount} 张 · 实付 ¥${order.paidAmount?.takeIf { it != "0.00" } ?: order.payableAmount ?: "0.00"}",
                    style = EvenroType.BodySmall,
                    color = EvenroColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = order.orderNo,
                    style = EvenroType.Hint,
                    color = EvenroColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun TicketSummaryCard(ticket: Ticket) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EvenroColors.Surface,
        border = BorderStroke(1.dp, EvenroColors.Line),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ticket.eventTitle ?: "票券",
                    style = EvenroType.SectionTitle,
                    fontSize = 15.sp,
                    color = EvenroColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = ticketStatusText(ticket.ticketStatus),
                    style = EvenroType.BodySmall,
                    color = if (ticket.ticketStatus == "VALID") EvenroColors.Primary else EvenroColors.TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = listOfNotNull(ticket.ticketTypeName, ticket.venueName, ticket.startTime).joinToString(" · "),
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
            )
            Text(text = ticket.ticketNo, style = EvenroType.Hint, color = EvenroColors.TextSecondary)
        }
    }
}

@Composable
private fun orderStatusText(status: String): String = stringResource(
    when (status) {
        "PAID" -> R.string.order_status_paid
        "CLOSED" -> R.string.order_status_closed
        "REFUNDING" -> R.string.order_status_refunding
        "REFUNDED" -> R.string.order_status_refunded
        else -> R.string.order_status_pending
    },
)

@Composable
private fun statusColor(status: String) = when (status) {
    "PAID" -> EvenroColors.Primary
    "REFUNDING", "REFUNDED" -> EvenroColors.Danger
    else -> EvenroColors.TextSecondary
}

@Composable
private fun ticketStatusText(status: String): String = stringResource(
    when (status) {
        "VALID" -> R.string.order_ticket_valid
        "USED" -> R.string.order_ticket_used
        else -> R.string.order_ticket_refunded
    },
)
