package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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

@Composable
internal fun RatesHeader(
    state: RatesUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (RatesFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.rates_data_status),
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        RatesWarnings(state)
        CurrencySearchField(query, onQueryChange, Modifier.padding(horizontal = 20.dp))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RatesFilter.entries.forEach { filter ->
                FxWatchFilterChip(
                    label = stringResource(filter.label),
                    selected = state.filter == filter,
                    onClick = { onFilterSelected(filter) }
                )
            }
        }
    }
}

@Composable
private fun RatesWarnings(state: RatesUiState) {
    if (state.refreshError == null && state.favoriteError == null) return
    val resources = LocalResources.current
    Column {
        state.refreshError?.let {
            WarningBanner(stringResource(R.string.rates_refresh_error, it.message(resources)))
        }
        state.favoriteError?.let {
            WarningBanner(stringResource(R.string.rates_favorite_error, it.message(resources)))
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
        RatesHeader(state = previewRatesState, query = "", onQueryChange = {}, onFilterSelected = {})
    }
}
