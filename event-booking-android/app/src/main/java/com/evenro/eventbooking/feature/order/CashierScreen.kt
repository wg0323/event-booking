package com.evenro.eventbooking.feature.order

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun CashierScreen(
    state: CashierUiState,
    onBack: () -> Unit,
    onPaySuccess: () -> Unit,
    onPayFail: () -> Unit,
    onRetryPay: () -> Unit,
    onOpenOrder: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(EvenroColors.Bg)) {
        EvenroAppBar(title = stringResource(R.string.cashier_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = state.eventTitle ?: "",
                style = EvenroType.SectionTitle,
                color = EvenroColors.Ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.cashier_amount, state.amount.ifBlank { "0.00" }),
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EvenroColors.Primary,
            )
            Text(
                text = stringResource(R.string.cashier_mock_tip),
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            if (state.busy) {
                Text(
                    text = stringResource(R.string.cashier_waiting),
                    style = EvenroType.BodySmall,
                    color = EvenroColors.Primary,
                )
            }
            state.message?.let { message ->
                Text(
                    text = message.asString(),
                    style = EvenroType.Body,
                    color = EvenroColors.Danger,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            EvenroButton(
                text = stringResource(R.string.cashier_pay_success),
                onClick = onPaySuccess,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
                loading = state.busy,
            )
            EvenroButton(
                text = stringResource(R.string.cashier_pay_fail),
                onClick = onPayFail,
                modifier = Modifier.fillMaxWidth(),
                style = EvenroButtonStyle.Ghost,
                enabled = !state.busy,
            )
            EvenroButton(
                text = stringResource(R.string.cashier_retry_pay),
                onClick = onRetryPay,
                modifier = Modifier.fillMaxWidth(),
                style = EvenroButtonStyle.Soft,
                enabled = !state.busy,
            )
            EvenroButton(
                text = stringResource(R.string.cashier_later),
                onClick = onOpenOrder,
                modifier = Modifier.fillMaxWidth(),
                style = EvenroButtonStyle.Ghost,
            )
        }
    }
}
