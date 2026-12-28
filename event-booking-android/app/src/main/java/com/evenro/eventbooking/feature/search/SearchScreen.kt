package com.evenro.eventbooking.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.asString
import com.evenro.eventbooking.core.designsystem.component.EmptyStateView
import com.evenro.eventbooking.core.designsystem.component.ErrorStateView
import com.evenro.eventbooking.core.designsystem.component.EventRow
import com.evenro.eventbooking.core.designsystem.component.EvenroButton
import com.evenro.eventbooking.core.designsystem.component.EvenroButtonStyle
import com.evenro.eventbooking.core.designsystem.component.EvenroChip
import com.evenro.eventbooking.core.designsystem.component.EvenroChipLook
import com.evenro.eventbooking.core.designsystem.component.EvenroIconButton
import com.evenro.eventbooking.core.designsystem.component.EvenroTextLink
import com.evenro.eventbooking.core.designsystem.component.SkeletonList
import com.evenro.eventbooking.core.designsystem.theme.EvenroColors
import com.evenro.eventbooking.core.designsystem.theme.EvenroShapes
import com.evenro.eventbooking.core.designsystem.theme.EvenroType
import com.evenro.eventbooking.core.model.CatalogOptions

private data class HotSuggestion(val labelRes: Int, val queryRes: Int)

private val hotSuggestions = listOf(
    HotSuggestion(R.string.suggest_1, R.string.suggest_query_1),
    HotSuggestion(R.string.suggest_2, R.string.suggest_query_2),
    HotSuggestion(R.string.suggest_3, R.string.suggest_query_3),
    HotSuggestion(R.string.suggest_4, R.string.suggest_query_4),
    HotSuggestion(R.string.suggest_5, R.string.suggest_query_5),
)

@Composable
fun SearchScreen(
    state: SearchUiState,
    query: String,
    filter: EventFilter,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onClearFilters: () -> Unit,
    onFilterClick: () -> Unit,
    onBack: () -> Unit,
    onEventClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Column(modifier = modifier.fillMaxSize().background(EvenroColors.Bg)) {
        SearchHeader(
            query = query,
            onQueryChange = onQueryChange,
            onClearQuery = onClearQuery,
            onFilterClick = onFilterClick,
            onBack = onBack,
            onSubmit = { focusManager.clearFocus() },
        )
        HotSearches(
            currentQuery = query,
            onSelect = { suggestion ->
                onQueryChange(suggestion)
                focusManager.clearFocus()
            },
        )
        if (filter.hasActiveFilters) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.search_filters_applied, filter.activeFilterCount),
                    style = EvenroType.Hint,
                    color = EvenroColors.TextSecondary,
                )
                EvenroTextLink(
                    text = stringResource(R.string.search_clear_filters),
                    onClick = onClearFilters,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (state) {
                is SearchUiState.Loading -> Column {
                    ResultCountRow(total = null, cityCode = filter.cityCode)
                    SkeletonList(itemCount = 3)
                }
                is SearchUiState.Error -> Column {
                    ResultCountRow(total = null, cityCode = filter.cityCode)
                    ErrorStateView(
                        title = stringResource(R.string.error_load_failed),
                        description = state.message.asString(),
                        onRetry = onRetry,
                    )
                }
                is SearchUiState.Empty -> Column {
                    ResultCountRow(total = 0, cityCode = filter.cityCode)
                    EmptyStateView(
                        title = stringResource(R.string.search_empty_title),
                        description = stringResource(R.string.search_empty_desc),
                        iconRes = R.drawable.ic_search,
                        actionLabel = stringResource(
                            if (filter.hasActiveFilters) R.string.search_clear_filters else R.string.search_edit_keyword,
                        ),
                        onAction = {
                            if (filter.hasActiveFilters) onClearFilters() else onClearQuery()
                        },
                    )
                }
                is SearchUiState.Content -> Column {
                    ResultCountRow(total = state.total, cityCode = state.filter.cityCode)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            items = state.items,
                            key = { it.id },
                            contentType = { "search_row" },
                        ) { event ->
                            EventRow(
                                event = event,
                                onClick = { onEventClick(event.id) },
                                subscribed = null,
                                onToggleSubscribe = null,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                        }
                        if (state.hasMore) {
                            item(key = "search_load_more", contentType = "footer") {
                                EvenroButton(
                                    text = stringResource(
                                        if (state.loadMoreFailed) R.string.events_load_more_failed else R.string.events_load_more,
                                    ),
                                    onClick = onLoadMore,
                                    style = EvenroButtonStyle.Ghost,
                                    loading = state.isLoadingMore,
                                    enabled = !state.isLoadingMore,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterClick: () -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(EvenroColors.Surface)
            .statusBarsPadding()
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EvenroIconButton(
            iconRes = R.drawable.ic_arrow_back,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
        )
        Surface(
            modifier = Modifier.weight(1f).height(46.dp),
            shape = EvenroShapes.Field,
            color = EvenroColors.Surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, EvenroColors.Line),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = EvenroColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            color = EvenroColors.TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = EvenroColors.Ink),
                        cursorBrush = SolidColor(EvenroColors.Primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(EvenroColors.BgAlt, RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        EvenroIconButton(
                            iconRes = R.drawable.ic_close,
                            contentDescription = stringResource(R.string.cd_clear),
                            onClick = onClearQuery,
                            buttonSize = 28.dp,
                            iconSize = 15.dp,
                            tint = EvenroColors.TextSecondary,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(2.dp))
        EvenroIconButton(
            iconRes = R.drawable.ic_tune,
            contentDescription = stringResource(R.string.cd_filter),
            onClick = onFilterClick,
        )
    }
}

@Composable
private fun HotSearches(
    currentQuery: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = stringResource(R.string.search_hot),
            color = EvenroColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hotSuggestions.forEach { suggestion ->
                val label = stringResource(suggestion.labelRes)
                val targetQuery = stringResource(suggestion.queryRes)
                EvenroChip(
                    text = label,
                    selected = currentQuery == targetQuery,
                    onClick = { onSelect(targetQuery) },
                    look = EvenroChipLook.Soft,
                )
            }
        }
    }
}

@Composable
private fun ResultCountRow(total: Int?, cityCode: String?) {
    val cityName = cityCode?.let { CatalogOptions.findCity(it) }?.let { stringResource(it.nameRes) }
    val searchingText = stringResource(R.string.search_searching)
    val prefixText = stringResource(R.string.search_result_prefix)
    val suffixText = stringResource(R.string.search_result_suffix)
    val text = buildAnnotatedString {
        if (total == null) {
            append(searchingText)
        } else {
            append(prefixText)
            withStyle(SpanStyle(color = EvenroColors.Ink, fontWeight = FontWeight.ExtraBold)) {
                append(total.toString())
            }
            append(suffixText)
        }
        if (cityName != null) {
            append(" · ")
            append(cityName)
        }
    }
    Text(
        text = text,
        color = EvenroColors.TextSecondary,
        fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
