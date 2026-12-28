package com.evenro.eventbooking.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroChip
import com.evenro.eventbooking.core.designsystem.component.EvenroChipLook
import com.evenro.eventbooking.core.designsystem.component.EvenroTextLink
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.CatalogOptions
import com.evenro.eventbooking.feature.auth.AuthScaffold

/** 城市与国家/地区选择（阶段 1 手动选择，可跳过保留空城市偏好）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectCityScreen(
    state: SelectCityUiState,
    onSelectCity: (String) -> Unit,
    onSelectCountry: (String) -> Unit,
    onRelocateClick: () -> Unit,
    onFinish: () -> Unit,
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
                text = stringResource(R.string.action_skip),
                onClick = onSkip,
                enabled = !saving,
            )
        },
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.city_kicker), style = EvenroType.Kicker)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = stringResource(R.string.city_title), style = EvenroType.AuthTitle)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.city_lead), style = EvenroType.Body)
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .background(EvenroColors.PrimaryWash)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(EvenroColors.PrimarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_my_location),
                    contentDescription = null,
                    tint = EvenroColors.Primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.city_locate_title),
                    color = EvenroColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.city_locate_desc),
                    style = EvenroType.Hint,
                    color = EvenroColors.TextSecondary,
                )
            }
            EvenroTextLink(text = stringResource(R.string.city_relocate), onClick = onRelocateClick)
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.label_country_region), style = EvenroType.SectionTitle.copy(fontSize = 15.sp))
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CatalogOptions.countries.forEach { country ->
                EvenroChip(
                    text = stringResource(country.nameRes),
                    selected = state.selectedCountryCode == country.code,
                    onClick = { onSelectCountry(country.code) },
                    look = EvenroChipLook.Soft,
                    enabled = !saving,
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = stringResource(R.string.city_hot_title), style = EvenroType.SectionTitle.copy(fontSize = 15.sp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = stringResource(R.string.city_hot_sub), style = EvenroType.Hint)
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CatalogOptions.cities.forEach { city ->
                EvenroChip(
                    text = stringResource(city.nameRes),
                    selected = state.selectedCityCode == city.code,
                    onClick = { onSelectCity(city.code) },
                    look = EvenroChipLook.Solid,
                    enabled = !saving,
                )
            }
        }
        if (state.saveState is SubmitState.Error) {
            Spacer(modifier = Modifier.height(12.dp))
            InlineAlert(
                text = state.saveState.message.asString(),
                tone = AlertTone.Danger,
                iconRes = R.drawable.ic_error_fill,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        EvenroButton(
            text = stringResource(if (saving) R.string.city_saving else R.string.city_finish),
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth(),
            loading = saving,
            enabled = !saving,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.city_legal),
            color = EvenroColors.TextMuted,
            fontSize = 10.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}
