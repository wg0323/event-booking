package com.evenro.eventbooking.feature.auth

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroPasswordField
import com.evenro.eventbooking.core.designsystem.component.EvenroTextLink
import com.evenro.eventbooking.core.designsystem.component.EvenroTextField
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.component.SurfaceCard
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun SignInScreen(
    state: SignInUiState,
    expired: Boolean,
    resetDone: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onSignUp: () -> Unit,
    onGuestBrowse: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthScaffold(onBack = onBack, modifier = modifier.background(EvenroColors.Surface)) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.auth_sign_in_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = stringResource(R.string.auth_sign_in_title), style = EvenroType.AuthTitle)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.auth_sign_in_lead), style = EvenroType.Body)
        if (expired) {
            Spacer(modifier = Modifier.height(12.dp))
            InlineAlert(text = stringResource(R.string.auth_session_expired), tone = AlertTone.Warn)
        }
        if (resetDone) {
            Spacer(modifier = Modifier.height(12.dp))
            InlineAlert(text = stringResource(R.string.auth_reset_success), tone = AlertTone.Info)
        }
        Spacer(modifier = Modifier.height(24.dp))
        EvenroTextField(
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.hint_email),
            label = stringResource(R.string.label_email),
            leadingIconRes = R.drawable.ic_mail,
            errorText = state.emailError?.let { errorTextOf(it) },
            enabled = state.submit !is SubmitState.Loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroPasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.hint_password),
            label = stringResource(R.string.label_password),
            errorText = state.passwordError?.let { errorTextOf(it) },
            enabled = state.submit !is SubmitState.Loading,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            EvenroTextLink(text = stringResource(R.string.auth_forgot_password), onClick = onForgotPassword)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (state.submit is SubmitState.Error) {
            InlineAlert(
                text = errorTextOf(state.submit.message),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        EvenroButton(
            text = stringResource(R.string.auth_login),
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            loading = state.submit is SubmitState.Loading,
            enabled = state.submit !is SubmitState.Loading,
        )
        Spacer(modifier = Modifier.height(20.dp))
        AuthAltRow(
            prefix = stringResource(R.string.auth_no_account),
            link = stringResource(R.string.auth_go_sign_up),
            onLinkClick = onSignUp,
        )
        Spacer(modifier = Modifier.height(18.dp))
        SurfaceCard(onClick = onGuestBrowse) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(EvenroColors.PrimaryWash),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = EvenroColors.Primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.auth_guest_title),
                        color = EvenroColors.Ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.auth_guest_desc),
                        style = EvenroType.Hint,
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = EvenroColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.auth_legal_prefix) +
                stringResource(R.string.auth_user_agreement) +
                stringResource(R.string.auth_and) +
                stringResource(R.string.auth_privacy_policy),
            color = EvenroColors.TextMuted,
            fontSize = 10.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
internal fun AuthAltRow(
    prefix: String,
    link: String,
    onLinkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = prefix, style = EvenroType.BodySmall, color = EvenroColors.TextSecondary)
        EvenroTextLink(text = link, onClick = onLinkClick)
    }
}

@Composable
internal fun errorTextOf(text: UiText): String = text.asString()
