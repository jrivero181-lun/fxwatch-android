package com.dev.fxwatch.feature.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.AmountField
import com.dev.fxwatch.core.designsystem.component.ErrorState
import com.dev.fxwatch.core.designsystem.component.FxWatchTopBar
import com.dev.fxwatch.core.designsystem.component.LoadingState
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.result.DomainError

@Composable
fun ConverterScreen(
    state: ConverterState,
    snackbarHostState: SnackbarHostState,
    onIntent: (ConverterIntent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    Scaffold(
        modifier = modifier,
        topBar = { FxWatchTopBar(title = stringResource(R.string.converter_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        val loadError = state.loadError
        when {
            state.isLoading -> LoadingState(contentModifier)
            loadError != null -> ErrorState(
                message = loadError.message(LocalResources.current),
                onRetry = { onIntent(ConverterIntent.Retry) },
                modifier = contentModifier
            )
            else -> ConverterContent(state, onIntent, contentModifier)
        }
    }
}

@Composable
private fun ConverterContent(
    state: ConverterState,
    onIntent: (ConverterIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AmountField(
            value = state.amountInput,
            onValueChange = { onIntent(ConverterIntent.AmountChanged(it)) },
            label = stringResource(R.string.converter_amount_label),
            modifier = Modifier.fillMaxWidth()
        )
        CurrencyPicker(
            label = stringResource(R.string.converter_from_label),
            selected = state.from,
            currencies = state.currencies,
            onSelect = { onIntent(ConverterIntent.SelectFrom(it)) },
            modifier = Modifier.fillMaxWidth()
        )
        IconButton(onClick = { onIntent(ConverterIntent.SwapCurrencies) }) {
            Icon(painterResource(R.drawable.ic_swap), contentDescription = stringResource(R.string.converter_swap))
        }
        CurrencyPicker(
            label = stringResource(R.string.converter_to_label),
            selected = state.to,
            currencies = state.currencies,
            onSelect = { onIntent(ConverterIntent.SelectTo(it)) },
            modifier = Modifier.fillMaxWidth()
        )
        ConversionResult(state)
    }
}

@Composable
private fun ConverterPreview(state: ConverterState) {
    FxWatchTheme {
        ConverterScreen(state = state, snackbarHostState = remember { SnackbarHostState() }, onIntent = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ConverterLoadingPreview() {
    ConverterPreview(ConverterState())
}

@Preview(showBackground = true)
@Composable
private fun ConverterErrorPreview() {
    ConverterPreview(ConverterState(isLoading = false, loadError = DomainError.Network))
}

@Preview(showBackground = true)
@Composable
private fun ConverterResultPreview() {
    ConverterPreview(previewResultState)
}
