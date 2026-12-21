package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.FxWatchFilterChip
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.WarningBanner
import com.dev.fxwatch.feature.rates.message
import com.dev.fxwatch.feature.rates.previewRatesState

// The data status and banners scroll away; the search field and chips stay pinned.
internal fun LazyListScope.ratesHeader(
    state: RatesUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (RatesFilter) -> Unit
) {
    item(key = "status") { DataStatus() }
    if (state.refreshError != null || state.favoriteError != null) {
        item(key = "warnings") { RatesWarnings(state) }
    }
    stickyHeader(key = "search") { SearchAndFilters(state.filter, query, onQueryChange, onFilterSelected) }
}

@Composable
private fun DataStatus() {
    Text(
        text = stringResource(R.string.rates_data_status),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RatesWarnings(state: RatesUiState) {
    val resources = LocalResources.current
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        state.refreshError?.let {
            WarningBanner(stringResource(R.string.rates_refresh_error, it.message(resources)))
        }
        state.favoriteError?.let {
            WarningBanner(stringResource(R.string.rates_favorite_error, it.message(resources)))
        }
    }
}

@Composable
private fun SearchAndFilters(
    selected: RatesFilter,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (RatesFilter) -> Unit
) {
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CurrencySearchField(query, onQueryChange)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatesFilter.entries.forEach { filter ->
                FxWatchFilterChip(
                    label = stringResource(filter.label),
                    selected = selected == filter,
                    onClick = { onFilterSelected(filter) }
                )
            }
        }
    }
}

private val RatesFilter.label: Int
    get() = when (this) {
        RatesFilter.ALL -> R.string.rates_filter_all
        RatesFilter.FAVORITES -> R.string.rates_filter_favorites
    }

@Preview(showBackground = true)
@Composable
private fun RatesHeaderPreview() {
    FxWatchTheme {
        LazyColumn {
            ratesHeader(state = previewRatesState, query = "", onQueryChange = {}, onFilterSelected = {})
        }
    }
}
