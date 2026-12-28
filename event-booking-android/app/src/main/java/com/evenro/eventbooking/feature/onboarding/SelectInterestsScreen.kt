package com.evenro.eventbooking.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroTextLink
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.feature.auth.AuthScaffold

@Composable
fun SelectInterestsScreen(
    state: SelectInterestsUiState,
    onToggle: (String) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val saving = state.saveState is SubmitState.Loading
    AuthScaffold(
        onBack = onBack,
        modifier = modifier.background(EvenroColors.Surface),
        showBrand = false,
        topBarTrailing = {
            EvenroTextLink(
                text = stringResource(R.string.interests_skip),
                onClick = onSkip,
                enabled = !saving,
            )
        },
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.interests_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = stringResource(R.string.interests_title),
                style = EvenroType.AuthTitle,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.interests_count, state.selected.size),
                color = EvenroColors.Primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.interests_lead), style = EvenroType.Body)
        Spacer(modifier = Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EventCategory.interestOrder.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { category ->
                        InterestCard(
                            category = category,
                            selected = category.code in state.selected,
                            onClick = { onToggle(category.code) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        if (state.limitHintVisible) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.interests_limit_hint),
                style = EvenroType.Hint,
                color = EvenroColors.Warning,
            )
        }
        if (state.minHintVisible) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.interests_min_hint),
                style = EvenroType.Hint,
                color = EvenroColors.Warning,
            )
        }
        if (state.saveState is SubmitState.Error) {
            Spacer(modifier = Modifier.height(10.dp))
            InlineAlert(
                text = state.saveState.message.asString(),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        EvenroButton(
            text = stringResource(if (saving) R.string.interests_saving else R.string.interests_next),
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
            loading = saving,
            enabled = !saving,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.interests_legal),
            color = EvenroColors.TextMuted,
            fontSize = 10.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun InterestCard(
    category: EventCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(category.labelRes)
    val cd = stringResource(if (selected) R.string.cd_interest_selected else R.string.cd_interest_unselected, label)
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.Button
            this.selected = selected
            contentDescription = cd
        },
        shape = shape,
        color = EvenroColors.Surface,
        border = BorderStroke(2.dp, if (selected) EvenroColors.Primary else Color.Transparent),
        shadowElevation = 0.dp,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(80.dp)) {
                Image(
                    painter = painterResource(category.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (selected) EvenroColors.Primary else EvenroColors.OnDarkChip)
                        .border(2.dp, EvenroColors.Surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = EvenroColors.Surface,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(category.iconRes),
                    contentDescription = null,
                    tint = EvenroColors.Primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    color = EvenroColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
