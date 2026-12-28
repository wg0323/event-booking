package com.evenro.eventbooking.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.AlertTone
import com.evenro.eventbooking.core.designsystem.component.Avatar
import com.evenro.eventbooking.core.designsystem.component.EvenroAppBar
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroChip
import com.evenro.eventbooking.core.designsystem.component.EvenroSheet
import com.evenro.eventbooking.core.designsystem.component.EvenroTextField
import com.evenro.eventbooking.core.designsystem.component.InlineAlert
import com.evenro.eventbooking.core.designsystem.component.SheetHeader
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.CatalogOptions
import com.evenro.eventbooking.core.model.EventCategory

/** 基础资料编辑：姓名、城市、简介、兴趣偏好（最多 3 个）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    state: EditProfileUiState,
    avatarUrl: String?,
    onDisplayNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onCitySelected: (String?) -> Unit,
    onToggleInterest: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val saving = state.submit is SubmitState.Loading
    var showCitySheet by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Surface)) {
        EvenroAppBar(title = stringResource(R.string.edit_title), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(
                    url = avatarUrl,
                    fallbackRes = R.drawable.avatar_user,
                    size = 82.dp,
                    contentDescription = stringResource(R.string.cd_avatar),
                    borderWidth = 3.dp,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            EvenroTextField(
                value = state.displayName,
                onValueChange = onDisplayNameChange,
                placeholder = stringResource(R.string.hint_name),
                label = stringResource(R.string.edit_name),
                leadingIconRes = R.drawable.ic_person,
                errorText = state.nameError?.asString(),
                enabled = !saving,
            )
            Spacer(modifier = Modifier.height(14.dp))
            EvenroTextField(
                value = state.bio,
                onValueChange = onBioChange,
                placeholder = stringResource(R.string.hint_bio),
                label = stringResource(R.string.edit_bio),
                leadingIconRes = R.drawable.ic_edit,
                enabled = !saving,
                singleLine = false,
                minHeight = 96.dp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = stringResource(R.string.edit_city), style = EvenroType.Label)
            Spacer(modifier = Modifier.height(6.dp))
            val cityName = state.cityCode?.let { CatalogOptions.findCity(it) }?.let { stringResource(it.nameRes) }
                ?: stringResource(R.string.city_none)
            Surface(
                onClick = { if (!saving) showCitySheet = true },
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
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = stringResource(R.string.edit_interests), style = EvenroType.Label)
                Text(
                    text = stringResource(R.string.edit_interests_count, state.interests.size),
                    color = EvenroColors.Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventCategory.interestOrder.forEach { category ->
                    EvenroChip(
                        text = stringResource(category.labelRes),
                        selected = category.code in state.interests,
                        onClick = { onToggleInterest(category.code) },
                        iconRes = category.iconRes,
                        enabled = !saving,
                    )
                }
            }
            if (state.interestLimitHint) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.interests_limit_hint),
                    style = EvenroType.Hint,
                    color = EvenroColors.Warning,
                )
            }
            if (state.submit is SubmitState.Error) {
                Spacer(modifier = Modifier.height(12.dp))
                InlineAlert(
                    text = state.submit.message.asString(),
                    tone = AlertTone.Danger,
                    iconRes = R.drawable.ic_error_fill,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            EvenroButton(
                text = stringResource(if (saving) R.string.edit_saving else R.string.edit_save),
                onClick = onSave,
                loading = saving,
                enabled = !saving,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showCitySheet) {
        EvenroSheet(onDismiss = { showCitySheet = false }) {
            SheetHeader(
                kicker = stringResource(R.string.edit_city),
                title = stringResource(R.string.city_select_title),
                subtitle = null,
                onClose = { showCitySheet = false },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                CityRow(
                    text = stringResource(R.string.city_none),
                    selected = state.cityCode == null,
                    onClick = {
                        onCitySelected(null)
                        showCitySheet = false
                    },
                )
                CatalogOptions.cities.forEach { city ->
                    CityRow(
                        text = stringResource(city.nameRes),
                        selected = state.cityCode == city.code,
                        onClick = {
                            onCitySelected(city.code)
                            showCitySheet = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CityRow(text: String, selected: Boolean, onClick: () -> Unit) {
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
