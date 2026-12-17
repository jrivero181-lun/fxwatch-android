package com.dev.fxwatch.feature.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.dev.fxwatch.core.designsystem.component.AmountField
import com.dev.fxwatch.core.designsystem.component.ErrorState
import com.dev.fxwatch.core.designsystem.component.LoadingState
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun ConverterRoute(modifier: Modifier = Modifier, viewModel: ConverterViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is ConverterEffect.ShowRefreshError -> this@repeatOnLifecycle.launch {
                        val message = effect.error.message(resources)
                        snackbarHostState.showSnackbar(resources.getString(R.string.converter_refresh_error, message))
                    }
                    ConverterEffect.HideKeyboard -> focusManager.clearFocus()
                }
            }
        }
    }

    ConverterScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        modifier = modifier
    )
}

@Composable
fun ConverterScreen(
    state: ConverterState,
    snackbarHostState: SnackbarHostState,
    onIntent: (ConverterIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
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
private fun ConversionResult(state: ConverterState) {
    val error = state.conversionError
    val result = state.result
    when {
        error != null -> Text(
            text = error.message(LocalResources.current),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
        result != null -> {
            val locale = LocalConfiguration.current.locales[0]
            Text(
                text = stringResource(R.string.converter_result, result.formatAmount(locale), state.to),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private val previewCurrencies = listOf("EUR" to "Euro", "GBP" to "British Pound", "USD" to "US Dollar").map {
    Currency(code = it.first, name = it.second, symbol = null, type = CurrencyType.FIAT)
}

private val previewRates = listOf("GBP" to "0.85", "USD" to "1.1").map {
    ExchangeRate(LocalDate.of(2026, 12, 15), "EUR", it.first, BigDecimal(it.second))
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
    ConverterPreview(
        ConverterState(
            isLoading = false,
            currencies = previewCurrencies,
            rates = previewRates,
            amountInput = "1250,5",
            result = BigDecimal("1375.55")
        )
    )
}
