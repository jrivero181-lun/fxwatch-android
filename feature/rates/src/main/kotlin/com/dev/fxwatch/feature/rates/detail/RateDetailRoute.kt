package com.dev.fxwatch.feature.rates.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun RateDetailRoute(quote: String, onBack: () -> Unit, onConvert: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = hiltViewModel<RateDetailViewModel, RateDetailViewModel.Factory> { it.create(quote) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    RateDetailScreen(
        state = state,
        onBack = onBack,
        onPeriodSelected = viewModel::onPeriodSelected,
        onRetry = viewModel::onRetry,
        onConvert = { onConvert(quote) },
        modifier = modifier
    )
}
