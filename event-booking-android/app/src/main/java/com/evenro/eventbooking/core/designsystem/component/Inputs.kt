package com.evenro.eventbooking.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.Validators
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType

@Composable
fun EvenroFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = EvenroType.Label, modifier = modifier)
}

/**
 * 设计稿 .field-box 输入框：圆角 14、浅灰底、聚焦主色描边。
 */
@Composable
fun EvenroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIconRes: Int? = null,
    enabled: Boolean = true,
    errorText: String? = null,
    hint: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minHeight: Dp = 48.dp,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        errorText != null -> EvenroColors.Danger
        focused -> EvenroColors.Primary
        else -> EvenroColors.Line
    }
    Column(modifier = modifier) {
        if (label != null) {
            EvenroFieldLabel(text = label)
            Box(modifier = Modifier.height(6.dp))
        }
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
            shape = EvenroShapes.Field,
            color = if (focused) EvenroColors.Surface else EvenroColors.Bg,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIconRes != null) {
                    Icon(
                        painter = painterResource(leadingIconRes),
                        contentDescription = null,
                        tint = EvenroColors.TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.size(8.dp))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            color = EvenroColors.TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = singleLine,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = if (enabled) EvenroColors.Ink else EvenroColors.TextMuted,
                        ),
                        cursorBrush = SolidColor(EvenroColors.Primary),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .onFocusChanged { focused = it.isFocused },
                    )
                }
                if (trailing != null) {
                    Box(modifier = Modifier.size(6.dp))
                    trailing()
                }
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = EvenroType.Hint,
                color = EvenroColors.Danger,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else if (hint != null) {
            Text(
                text = hint,
                style = EvenroType.Hint,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** 密码输入：带可见性切换。 */
@Composable
fun EvenroPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    errorText: String? = null,
    hint: String? = null,
    enabled: Boolean = true,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onDone: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    EvenroTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier,
        label = label,
        leadingIconRes = R.drawable.ic_lock,
        enabled = enabled,
        errorText = errorText,
        hint = hint,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = keyboardActions,
        trailing = {
            EvenroIconButton(
                iconRes = R.drawable.ic_visibility,
                contentDescription = stringResource(if (visible) R.string.cd_hide_password else R.string.cd_show_password),
                onClick = { visible = !visible },
                buttonSize = 28.dp,
                iconSize = 18.dp,
                tint = EvenroColors.TextMuted,
            )
        },
    )
}

/** 6 位验证码输入：单输入框覆盖 6 个格子。 */
@Composable
fun OtpInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = Validators.OTP_LENGTH,
) {
    var focused by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth().height(52.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(length) { index ->
                val char = value.getOrNull(index)?.toString().orEmpty()
                val active = focused && index == value.length.coerceAtMost(length - 1)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) EvenroColors.Surface else EvenroColors.Bg)
                        .border(
                            width = 1.dp,
                            color = if (active) EvenroColors.Primary else EvenroColors.Line,
                            shape = RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = char,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EvenroColors.Ink,
                    )
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(Validators.digitsOnly(it, length)) },
            singleLine = true,
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
            cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .onFocusChanged { focused = it.isFocused },
        )
    }
}

/** 勾选行：自定义复选框（主色底 + 对勾图标）。 */
@Composable
fun EvenroCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (checked) EvenroColors.Primary else EvenroColors.Surface)
                .border(
                    width = 1.dp,
                    color = if (checked) EvenroColors.Primary else EvenroColors.LineStrong,
                    shape = RoundedCornerShape(5.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = EvenroColors.Surface,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Box(modifier = Modifier.size(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

/** 环形选择点（如单选），纯视觉。 */
@Composable
fun EvenroDot(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(EvenroColors.Surface)
            .border(2.dp, if (selected) EvenroColors.Primary else EvenroColors.LineStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(EvenroColors.Primary),
            )
        }
    }
}
