package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.formatRate
import com.dev.fxwatch.feature.rates.previewRateItem

@Composable
internal fun RateRow(item: RateItem, onClick: () -> Unit, onToggleFavorite: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val rate = remember(item.rate, locale) { item.rate.formatRate(locale) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = item.code, style = MaterialTheme.typography.titleMedium)
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(text = rate, style = MaterialTheme.typography.titleMedium)
        FavoriteButton(item, onToggleFavorite)
    }
}

@Composable
private fun FavoriteButton(item: RateItem, onClick: () -> Unit) {
    val icon = if (item.isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline
    val description = if (item.isFavorite) R.string.rates_remove_favorite else R.string.rates_add_favorite
    val colors = MaterialTheme.colorScheme

    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description, item.code),
            tint = if (item.isFavorite) colors.primary else colors.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RateRowPreview() {
    FxWatchTheme {
        RateRow(item = previewRateItem, onClick = {}, onToggleFavorite = {})
    }
}
