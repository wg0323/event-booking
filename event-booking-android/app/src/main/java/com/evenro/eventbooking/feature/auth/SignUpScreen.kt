package com.evenro.eventbooking.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroCheckRow
import com.evenro.eventbooking.core.designsystem.component.EvenroPasswordField
import com.evenro.eventbooking.core.designsystem.component.EvenroTextField
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun SignUpScreen(
    state: SignUpUiState,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onAgreedChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onGoSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = state.submit is SubmitState.Loading
    AuthScaffold(onBack = onBack, modifier = modifier.background(EvenroColors.Surface)) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.auth_sign_up_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = stringResource(R.string.auth_sign_up_title), style = EvenroType.AuthTitle)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.auth_sign_up_lead), style = EvenroType.Body)
        Spacer(modifier = Modifier.height(24.dp))
        EvenroTextField(
            value = state.displayName,
            onValueChange = onDisplayNameChange,
            placeholder = stringResource(R.string.hint_name),
            label = stringResource(R.string.label_name),
            leadingIconRes = R.drawable.ic_person,
            errorText = state.nameError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroTextField(
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.hint_email_signup),
            label = stringResource(R.string.label_email),
            leadingIconRes = R.drawable.ic_mail,
            errorText = state.emailError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroPasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.hint_password_signup),
            label = stringResource(R.string.label_password),
            errorText = state.passwordError?.let { errorTextOf(it) },
            hint = stringResource(R.string.hint_password_tip),
            enabled = !loading,
        )
        Spacer(modifier = Modifier.height(14.dp))
        EvenroPasswordField(
            value = state.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = stringResource(R.string.hint_confirm_password),
            label = stringResource(R.string.label_confirm_password),
            errorText = state.confirmError?.let { errorTextOf(it) },
            enabled = !loading,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        )
        Spacer(modifier = Modifier.height(10.dp))
        EvenroCheckRow(
            checked = state.agreed,
            onCheckedChange = onAgreedChange,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = agreementText(),
                style = EvenroType.BodySmall,
                color = EvenroColors.TextSecondary,
            )
        }
        if (state.agreeError != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorTextOf(state.agreeError),
                style = EvenroType.Hint,
                color = EvenroColors.Danger,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (state.submit is SubmitState.Error) {
            InlineAlert(
                text = errorTextOf(state.submit.message),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        EvenroButton(
            text = stringResource(R.string.auth_create_account),
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            loading = loading,
            enabled = !loading,
        )
        Spacer(modifier = Modifier.height(20.dp))
        AuthAltRow(
            prefix = stringResource(R.string.auth_has_account),
            link = stringResource(R.string.auth_go_sign_in),
            onLinkClick = onGoSignIn,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun agreementText(): AnnotatedString {
    val prefix = stringResource(R.string.auth_agree_prefix)
    val agreement = stringResource(R.string.auth_user_agreement)
    val and = stringResource(R.string.auth_and)
    val privacy = stringResource(R.string.auth_privacy_policy)
    val linkStyle = SpanStyle(color = EvenroColors.Primary, fontWeight = FontWeight.Bold)
    return buildAnnotatedString {
        append(prefix)
        append(" ")
        withStyle(linkStyle) { append(agreement) }
        append(" ")
        append(and)
        append(" ")
        withStyle(linkStyle) { append(privacy) }
    }
}
