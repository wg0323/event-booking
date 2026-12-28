package com.evenro.eventbooking.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroPasswordField
import com.evenro.eventbooking.core.designsystem.component.EvenroTextField
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun ResetPasswordScreen(
    state: ResetPasswordUiState,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = state.submit is SubmitState.Loading
    AuthScaffold(onBack = onBack, modifier = modifier.background(EvenroColors.Surface)) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.auth_reset_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = stringResource(R.string.auth_reset_title), style = EvenroType.AuthTitle)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.auth_reset_lead), style = EvenroType.Body)
        Spacer(modifier = Modifier.height(24.dp))
        EvenroTextField(
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.hint_email_login),
            label = stringResource(R.string.label_registered_email),
            leadingIconRes = R.drawable.ic_mail,
            errorText = state.emailError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroTextField(
            value = state.code,
            onValueChange = onCodeChange,
            placeholder = stringResource(R.string.hint_code),
            label = stringResource(R.string.label_verification_code),
            leadingIconRes = R.drawable.ic_lock,
            errorText = state.codeError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            trailing = {
                val canSend = state.countdownSeconds == 0 && !state.isSendingCode && !loading
                val label = when {
                    state.isSendingCode -> stringResource(R.string.auth_sending_code)
                    state.countdownSeconds > 0 -> stringResource(R.string.auth_resend_countdown, state.countdownSeconds)
                    else -> stringResource(R.string.auth_send_code)
                }
                Surface(
                    onClick = onSendCode,
                    enabled = canSend,
                    color = Color.Transparent,
                    contentColor = if (canSend) EvenroColors.Primary else EvenroColors.TextMuted,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            },
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroPasswordField(
            value = state.newPassword,
            onValueChange = onNewPasswordChange,
            placeholder = stringResource(R.string.hint_password_signup),
            label = stringResource(R.string.label_new_password),
            errorText = state.passwordError?.let { errorTextOf(it) },
            enabled = !loading,
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroPasswordField(
            value = state.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = stringResource(R.string.hint_new_password),
            label = stringResource(R.string.label_confirm_new_password),
            errorText = state.confirmError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = stringResource(R.string.auth_reset_hint), style = EvenroType.Hint)
        if (state.notice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            InlineAlert(text = errorTextOf(state.notice), tone = AlertTone.Info)
        }
        if (state.submit is SubmitState.Error) {
            Spacer(modifier = Modifier.height(10.dp))
            InlineAlert(
                text = errorTextOf(state.submit.message),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        EvenroButton(
            text = stringResource(R.string.auth_reset_submit),
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            loading = loading,
            enabled = !loading,
        )
        Spacer(modifier = Modifier.height(20.dp))
        AuthAltRow(
            prefix = stringResource(R.string.auth_remembered),
            link = stringResource(R.string.auth_back_to_sign_in),
            onLinkClick = onBackToSignIn,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}
