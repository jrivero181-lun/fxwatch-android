package com.dev.fxwatch.feature.rates.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.component.FxWatchFilterChip
import com.dev.fxwatch.core.domain.model.HistoryPeriod
import com.dev.fxwatch.feature.rates.R

@Composable
internal fun PeriodSelector(selected: HistoryPeriod, onSelect: (HistoryPeriod) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryPeriod.entries.forEach { period ->
            FxWatchFilterChip(
                label = stringResource(period.label()),
                selected = period == selected,
                onClick = { onSelect(period) }
            )
        }
    }
}

private fun HistoryPeriod.label(): Int = when (this) {
    HistoryPeriod.WEEK -> R.string.rate_detail_period_week
    HistoryPeriod.MONTH -> R.string.rate_detail_period_month
    HistoryPeriod.QUARTER -> R.string.rate_detail_period_quarter
    HistoryPeriod.YEAR -> R.string.rate_detail_period_year
}
