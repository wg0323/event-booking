package com.evenro.eventbooking.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroTextLink
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.component.OtpInputRow
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun VerifyEmailScreen(
    email: String,
    state: VerifyEmailUiState,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthScaffold(onBack = onBack, modifier = modifier.background(EvenroColors.Surface)) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.auth_verify_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = stringResource(R.string.auth_verify_title), style = EvenroType.AuthTitle)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = buildAnnotatedString {
                val lead = stringResource(R.string.auth_verify_lead, email)
                append(lead)
            },
            style = EvenroType.Body,
        )
        Spacer(modifier = Modifier.height(24.dp))
        OtpInputRow(
            value = state.code,
            onValueChange = onCodeChange,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.auth_resend_prefix),
                style = EvenroType.BodySmall,
                color = EvenroColors.TextMuted,
            )
            if (state.countdownSeconds > 0) {
                Text(
                    text = stringResource(R.string.auth_resend_countdown, state.countdownSeconds),
                    color = EvenroColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                )
            } else {
                EvenroTextLink(
                    text = stringResource(if (state.isResending) R.string.auth_sending_code else R.string.auth_resend),
                    onClick = onResend,
                    enabled = !state.isResending,
                )
            }
        }
        if (state.notice != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InlineAlert(text = errorTextOf(state.notice), tone = AlertTone.Info)
        }
        if (state.error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InlineAlert(
                text = errorTextOf(state.error),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        InlineAlert(text = stringResource(R.string.auth_verify_tip), tone = AlertTone.Info)
        Spacer(modifier = Modifier.height(16.dp))
        EvenroButton(
            text = stringResource(if (state.isVerifying) R.string.auth_verifying else R.string.auth_verify_submit),
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            loading = state.isVerifying,
            enabled = !state.isVerifying,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EvenroTextLink(text = stringResource(R.string.auth_change_email), onClick = onChangeEmail)
            Text(text = " · ", style = EvenroType.BodySmall, color = EvenroColors.TextMuted)
            EvenroTextLink(text = stringResource(R.string.auth_back_to_sign_in), onClick = onBackToSignIn)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
