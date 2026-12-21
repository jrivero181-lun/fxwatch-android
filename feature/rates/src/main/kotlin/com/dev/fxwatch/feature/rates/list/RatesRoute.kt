package com.dev.fxwatch.feature.rates.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun RatesRoute(onRateClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: RatesViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    RatesScreen(
        state = state,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        onFilterSelected = viewModel::onFilterSelected,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onToggleFavorite = viewModel::onToggleFavorite,
        onRateClick = onRateClick,
        modifier = modifier
    )
}
