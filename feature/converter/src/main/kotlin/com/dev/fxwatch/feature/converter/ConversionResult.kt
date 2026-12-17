package com.dev.fxwatch.feature.converter

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource

@Composable
internal fun ConversionResult(state: ConverterState) {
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
