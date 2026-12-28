package com.evenro.eventbooking.feature.filters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.TimeFilterOption
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroChip
import com.evenro.eventbooking.core.designsystem.component.EvenroChipLook
import com.evenro.eventbooking.core.designsystem.component.EvenroDivider
import com.evenro.eventbooking.core.designsystem.component.EvenroSheet
import com.evenro.eventbooking.core.designsystem.component.EvenroTextField
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.component.SheetHeader
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.CatalogOptions
import com.evenro.eventbooking.core.model.EventCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltersScreen(
    state: FiltersUiState,
    onToggleCategory: (String) -> Unit,
    onSelectTimeOption: (TimeFilterOption) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onSelectCity: (String?) -> Unit,
    onMinPriceChange: (String) -> Unit,
    onMaxPriceChange: (String) -> Unit,
    onTogglePricePreset: (PricePreset) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    var showCitySheet by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Surface)) {
        EvenroAppBar(
            title = stringResource(R.string.filter_title),
            onBack = onBack,
        )
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            FilterSection(title = stringResource(R.string.filter_category)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EventCategory.entries.forEach { category ->
                        EvenroChip(
                            text = stringResource(category.labelRes),
                            selected = category.code in draft.categories,
                            onClick = { onToggleCategory(category.code) },
                            iconRes = category.iconRes,
                            enabled = !state.isCounting,
                        )
                    }
                }
            }
            FilterSection(title = stringResource(R.string.filter_time)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimeOptionItem.entries.forEach { option ->
                        EvenroChip(
                            text = stringResource(option.labelRes),
                            selected = draft.timeOption == option.option,
                            onClick = { onSelectTimeOption(option.option) },
                            enabled = !state.isCounting,
                        )
                    }
                }
                if (draft.timeOption == TimeFilterOption.CUSTOM) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EvenroTextField(
                            value = draft.customStartDate,
                            onValueChange = onStartDateChange,
                            placeholder = stringResource(R.string.filter_start_date),
                            leadingIconRes = R.drawable.ic_calendar_month,
                            enabled = !state.isCounting,
                            minHeight = 44.dp,
                            modifier = Modifier.weight(1f),
                        )
                        EvenroTextField(
                            value = draft.customEndDate,
                            onValueChange = onEndDateChange,
                            placeholder = stringResource(R.string.filter_end_date),
                            leadingIconRes = R.drawable.ic_calendar_month,
                            enabled = !state.isCounting,
                            minHeight = 44.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.filter_date_placeholder),
                        style = EvenroType.Hint,
                    )
                }
            }
            FilterSection(title = stringResource(R.string.filter_place)) {
                val cityName = draft.cityCode?.let { CatalogOptions.findCity(it) }?.let { stringResource(it.nameRes) }
                    ?: stringResource(R.string.filter_city_any)
                Surface(
                    onClick = { if (!state.isCounting) showCitySheet = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = EvenroShapes.Field,
                    color = EvenroColors.Bg,
                    border = BorderStroke(1.dp, EvenroColors.Line),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_location_on),
                            contentDescription = null,
                            tint = EvenroColors.TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cityName,
                            color = EvenroColors.Ink,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_expand_more),
                            contentDescription = null,
                            tint = EvenroColors.TextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = stringResource(R.string.filter_place_hint), style = EvenroType.Hint)
            }
            FilterSection(title = stringResource(R.string.filter_price)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pricePresets.forEach { preset ->
                        EvenroChip(
                            text = stringResource(preset.labelRes),
                            selected = draft.minPrice == preset.minPrice && draft.maxPrice == preset.maxPrice,
                            onClick = { onTogglePricePreset(preset) },
                            enabled = !state.isCounting,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EvenroTextField(
                        value = draft.minPrice.orEmpty(),
                        onValueChange = onMinPriceChange,
                        placeholder = stringResource(R.string.filter_min_price),
                        leadingIconRes = R.drawable.ic_sell,
                        enabled = !state.isCounting,
                        minHeight = 44.dp,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    EvenroTextField(
                        value = draft.maxPrice.orEmpty(),
                        onValueChange = onMaxPriceChange,
                        placeholder = stringResource(R.string.filter_max_price),
                        leadingIconRes = R.drawable.ic_sell,
                        enabled = !state.isCounting,
                        minHeight = 44.dp,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = stringResource(R.string.filter_hint),
                style = EvenroType.Hint,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            if (state.error != null) {
                InlineAlert(
                    text = state.error.asString(),
                    tone = AlertTone.Danger,
                    iconRes = R.drawable.ic_error_fill,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        EvenroDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EvenroColors.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EvenroButton(
                text = stringResource(R.string.filter_reset),
                onClick = onReset,
                style = EvenroButtonStyle.Ghost,
                enabled = !state.isCounting,
                modifier = Modifier.width(104.dp),
            )
            EvenroButton(
                text = stringResource(R.string.filter_apply),
                onClick = onApply,
                loading = state.isCounting,
                enabled = !state.isCounting,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showCitySheet) {
        EvenroSheet(onDismiss = { showCitySheet = false }) {
            SheetHeader(
                kicker = stringResource(R.string.filter_place),
                title = stringResource(R.string.city_select_title),
                subtitle = null,
                onClose = { showCitySheet = false },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                CitySheetRow(
                    text = stringResource(R.string.filter_city_any),
                    selected = draft.cityCode == null,
                    onClick = {
                        onSelectCity(null)
                        showCitySheet = false
                    },
                )
                CatalogOptions.cities.forEach { city ->
                    CitySheetRow(
                        text = stringResource(city.nameRes),
                        selected = draft.cityCode == city.code,
                        onClick = {
                            onSelectCity(city.code)
                            showCitySheet = false
                        },
                    )
                }
            }
        }
    }
}

private enum class TimeOptionItem(val option: TimeFilterOption, val labelRes: Int) {
    TODAY(TimeFilterOption.TODAY, R.string.filter_today),
    TOMORROW(TimeFilterOption.TOMORROW, R.string.filter_tomorrow),
    THIS_WEEK(TimeFilterOption.THIS_WEEK, R.string.filter_this_week),
    CUSTOM(TimeFilterOption.CUSTOM, R.string.filter_custom),
}

@Composable
private fun FilterSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(
            text = title,
            color = EvenroColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
    EvenroDivider()
}

@Composable
private fun CitySheetRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = if (selected) EvenroColors.Primary else EvenroColors.Ink,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = EvenroColors.Primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
