package com.dev.fxwatch.feature.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.FxWatchFilterChip
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme

@Composable
internal fun QuickAmounts(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.converter_quick_amount_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ConverterState.QuickAmounts.forEach { amount ->
                val label = remember(amount, locale) { amount.formatQuickAmount(locale) }
                FxWatchFilterChip(
                    label = label,
                    selected = amount == selected,
                    onClick = { onSelect(amount) },
                    modifier = Modifier.height(36.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickAmountsPreview() {
    FxWatchTheme {
        QuickAmounts(selected = 100, onSelect = {}, modifier = Modifier.padding(20.dp))
    }
}
