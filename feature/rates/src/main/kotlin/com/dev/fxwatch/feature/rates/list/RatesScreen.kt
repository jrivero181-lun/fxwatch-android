package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.ErrorState
import com.dev.fxwatch.core.designsystem.component.FxWatchTopBar
import com.dev.fxwatch.core.designsystem.component.LoadingState
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.message
import com.dev.fxwatch.feature.rates.previewRatesState
import kotlinx.coroutines.flow.drop

@Composable
fun RatesScreen(
    state: RatesUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (RatesFilter) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRateClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FxWatchTopBar(title = stringResource(R.string.rates_title)) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        val loadError = state.loadError
        when {
            state.isLoading -> LoadingState(contentModifier)
            loadError != null -> ErrorState(
                message = loadError.message(LocalResources.current),
                onRetry = onRetry,
                modifier = contentModifier
            )
            else -> Column(modifier = contentModifier) {
                RatesHeader(
                    state = state,
                    query = query,
                    onQueryChange = onQueryChange,
                    onFilterSelected = onFilterSelected,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                RatesList(state, query, onRefresh, onToggleFavorite, onRateClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatesList(
    state: RatesUiState,
    query: String,
    onRefresh: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRateClick: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val favorites = remember(state.rates) { state.rates.filter { it.isFavorite }.map { it.code } }
    val search by rememberUpdatedState(state.filter to query)
    val emptyMessage = emptyMessage(state, query)

    // Runs before layout, so the list keeps its position instead of following the first visible key.
    DisposableEffect(favorites) {
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onDispose {}
    }

    // Skips the first value, so coming back to the tab keeps the position.
    LaunchedEffect(listState) {
        snapshotFlow { search }.drop(1).collect { listState.scrollToItem(0) }
    }

    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            items(state.rates, key = { it.code }) { item ->
                RateRow(
                    item = item,
                    onClick = { onRateClick(item.code) },
                    onToggleFavorite = { onToggleFavorite(item.code) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
            emptyMessage?.let { message ->
                item(key = "empty") { EmptyMessage(message) }
            }
        }
    }
}

@Composable
private fun emptyMessage(state: RatesUiState, query: String): String? = when {
    state.rates.isNotEmpty() -> null
    query.isNotBlank() -> stringResource(R.string.rates_empty_search, query.trim())
    state.filter == RatesFilter.FAVORITES && state.favoriteError == null -> stringResource(
        R.string.rates_empty_favorites
    )
    else -> null
}

@Composable
private fun EmptyMessage(message: String) {
    Text(
        text = message,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RatesPreview(state: RatesUiState, query: String = "") {
    FxWatchTheme {
        RatesScreen(
            state = state,
            query = query,
            onQueryChange = {},
            onFilterSelected = {},
            onRefresh = {},
            onRetry = {},
            onToggleFavorite = {},
            onRateClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RatesLoadingPreview() {
    RatesPreview(RatesUiState())
}

@Preview(showBackground = true)
@Composable
private fun RatesErrorPreview() {
    RatesPreview(RatesUiState(isLoading = false, loadError = DomainError.Network))
}

@Preview(showBackground = true)
@Composable
private fun RatesContentPreview() {
    RatesPreview(previewRatesState)
}

@Preview(showBackground = true)
@Composable
private fun RatesEmptySearchPreview() {
    RatesPreview(RatesUiState(isLoading = false), query = "zzz")
}

@Preview(showBackground = true)
@Composable
private fun RatesEmptyFavoritesPreview() {
    RatesPreview(RatesUiState(isLoading = false, filter = RatesFilter.FAVORITES))
}
