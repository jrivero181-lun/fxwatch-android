package com.dev.fxwatch.feature.rates.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.ErrorState
import com.dev.fxwatch.core.designsystem.component.FxWatchTopBar
import com.dev.fxwatch.core.designsystem.component.LoadingState
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.model.HistoryPeriod
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.WarningBanner
import com.dev.fxwatch.feature.rates.formatChange
import com.dev.fxwatch.feature.rates.formatDate
import com.dev.fxwatch.feature.rates.formatRate
import com.dev.fxwatch.feature.rates.message
import com.dev.fxwatch.feature.rates.previewDetailState
import com.dev.fxwatch.feature.rates.roundChange
import java.math.BigDecimal

@Composable
fun RateDetailScreen(
    state: RateDetailUiState,
    onBack: () -> Unit,
    onPeriodSelected: (HistoryPeriod) -> Unit,
    onRetry: () -> Unit,
    onConvert: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FxWatchTopBar(title = stringResource(R.string.rate_detail_title, state.quote), onBack = onBack) }
    ) { padding ->
        val resources = LocalResources.current
        val loadError = state.loadError
        val history = state.history
        Column(modifier = Modifier.padding(padding)) {
            state.refreshError?.let {
                WarningBanner(stringResource(R.string.rates_refresh_error, it.message(resources)), onRetry = onRetry)
            }
            PeriodSelector(selected = state.period, onSelect = onPeriodSelected)
            when {
                loadError != null -> ErrorState(message = loadError.message(resources), onRetry = onRetry)
                state.isLoading || history == null -> LoadingState()
                else -> HistoryContent(history, onConvert)
            }
        }
    }
}

@Composable
private fun HistoryContent(history: RateHistory, onConvert: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        history.latest?.let { LatestRate(it, history.quote) }
        if (history.points.size < 2) {
            Text(
                text = stringResource(R.string.rate_detail_not_enough_data),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            PeriodChange(history)
            RateChart(points = history.points, modifier = Modifier.fillMaxWidth())
        }
        Button(onClick = onConvert, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.rate_detail_convert))
        }
    }
}

@Composable
private fun LatestRate(latest: RatePoint, quote: String) {
    val locale = LocalConfiguration.current.locales[0]
    val rate = remember(latest, locale) { latest.rate.formatRate(locale) }
    Text(
        text = stringResource(R.string.rate_detail_rate, rate, quote),
        style = MaterialTheme.typography.headlineSmall
    )
}

@Composable
private fun PeriodChange(history: RateHistory) {
    val locale = LocalConfiguration.current.locales[0]
    val change = remember(history) { history.changePercent }
    val from = remember(history, locale) { history.points.first().date.formatDate(locale) }
    val to = remember(history, locale) { history.points.last().date.formatDate(locale) }

    Column {
        if (change != null) {
            Text(
                text = remember(change, locale) { change.formatChange(locale) },
                style = MaterialTheme.typography.titleMedium,
                color = changeColor(change)
            )
        }
        Text(
            text = stringResource(R.string.rate_detail_dates, from, to),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun changeColor(change: BigDecimal) = when (change.roundChange().signum()) {
    1 -> FxWatchTheme.extendedColors.success
    -1 -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun RateDetailPreview(state: RateDetailUiState) {
    FxWatchTheme {
        RateDetailScreen(state = state, onBack = {}, onPeriodSelected = {}, onRetry = {}, onConvert = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RateDetailLoadingPreview() {
    RateDetailPreview(RateDetailUiState(quote = "USD"))
}

@Preview(showBackground = true)
@Composable
private fun RateDetailErrorPreview() {
    RateDetailPreview(RateDetailUiState(quote = "USD", isLoading = false, loadError = DomainError.Network))
}

@Preview(showBackground = true)
@Composable
private fun RateDetailContentPreview() {
    RateDetailPreview(previewDetailState)
}
