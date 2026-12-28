package com.dev.fxwatch.feature.converter

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
    // Which card opened the currency sheet; UI-only state, like the field focus
    var picking by rememberSaveable { mutableStateOf<PickerTarget?>(null) }
    val focusManager = LocalFocusManager.current
    // The sheet hides the keyboard, which would otherwise cover it
    val openPicker = { target: PickerTarget ->
        focusManager.clearFocus()
        picking = target
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SendAmountCard(
            amountInput = state.amountInput,
            currency = state.from,
            onAmountChange = { onIntent(ConverterIntent.AmountChanged(it)) },
            onCurrencyClick = { openPicker(PickerTarget.FROM) }
        )
        FilledIconButton(onClick = { onIntent(ConverterIntent.SwapCurrencies) }, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_swap),
                contentDescription = stringResource(R.string.converter_swap),
                modifier = Modifier.size(22.dp)
            )
        }
        ReceiveAmountCard(state = state, onCurrencyClick = { openPicker(PickerTarget.TO) })
        QuickAmounts(
            selected = state.selectedQuickAmount,
            onSelect = { onIntent(ConverterIntent.SelectQuickAmount(it)) },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
    }

    picking?.let { target ->
        CurrencyPickerSheet(
            title = stringResource(target.title),
            currencies = state.currencies,
            selected = target.selected(state),
            onSelect = { code -> onIntent(target.intent(code)) },
            onDismiss = { picking = null }
        )
    }
}

private enum class PickerTarget(@StringRes val title: Int) {
    FROM(R.string.converter_send_picker_title),
    TO(R.string.converter_receive_picker_title);

    fun selected(state: ConverterState): String = if (this == FROM) state.from else state.to

    fun intent(code: String): ConverterIntent =
        if (this == FROM) ConverterIntent.SelectFrom(code) else ConverterIntent.SelectTo(code)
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

@Preview(showBackground = true)
@Composable
private fun ConverterEmptyAmountPreview() {
    ConverterPreview(previewEmptyAmountState)
}

@Preview(showBackground = true)
@Composable
private fun ConverterConversionErrorPreview() {
    ConverterPreview(previewConversionErrorState)
}
