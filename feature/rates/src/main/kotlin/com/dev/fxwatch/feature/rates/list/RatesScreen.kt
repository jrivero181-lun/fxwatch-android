package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.dev.fxwatch.core.designsystem.component.ErrorState
import com.dev.fxwatch.core.designsystem.component.FxWatchTopBar
import com.dev.fxwatch.core.designsystem.component.LoadingState
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.WarningBanner
import com.dev.fxwatch.feature.rates.message
import com.dev.fxwatch.feature.rates.previewRatesState

@Composable
fun RatesScreen(
    state: RatesUiState,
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
                RatesWarnings(state)
                RatesList(state, onRefresh, onToggleFavorite, onRateClick)
            }
        }
    }
}

@Composable
private fun RatesWarnings(state: RatesUiState) {
    val resources = LocalResources.current
    state.refreshError?.let {
        WarningBanner(stringResource(R.string.rates_refresh_error, it.message(resources)))
    }
    state.favoriteError?.let {
        WarningBanner(stringResource(R.string.rates_favorite_error, it.message(resources)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatesList(
    state: RatesUiState,
    onRefresh: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRateClick: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val favorites = remember(state.rates) { state.rates.filter { it.isFavorite }.map { it.code } }

    // Runs before layout, so the list keeps its position instead of following the first visible key.
    DisposableEffect(favorites) {
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onDispose {}
    }

    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            items(state.rates, key = { it.code }) { item ->
                RateRow(
                    item = item,
                    onClick = { onRateClick(item.code) },
                    onToggleFavorite = { onToggleFavorite(item.code) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun RatesPreview(state: RatesUiState) {
    FxWatchTheme {
        RatesScreen(state = state, onRefresh = {}, onRetry = {}, onToggleFavorite = {}, onRateClick = {})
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
