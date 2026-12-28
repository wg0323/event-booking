package com.evenro.eventbooking.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors

/** 品牌字标：Evenro. */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Text(
            text = stringResource(R.string.brand_name),
            color = EvenroColors.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
        )
        Text(
            text = stringResource(R.string.brand_dot),
            color = EvenroColors.Primary,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/**
 * 认证 / 引导页统一外壳：顶部返回 + 品牌字标，下方可滚动表单区。
 */
@Composable
fun AuthScaffold(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showBrand: Boolean = true,
    topBarTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                EvenroIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.offset(x = (-8).dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (topBarTrailing != null) {
                topBarTrailing()
            } else if (showBrand) {
                BrandMark()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 6.dp, bottom = 28.dp),
            content = content,
        )
    }
}
