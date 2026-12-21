package com.dev.fxwatch.feature.rates.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.font.FontWeight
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
    val typography = MaterialTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            // The star button adds 14 dp around its 20 dp icon, so the icon ends 20 dp from the edge.
            .padding(start = 20.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.code,
            modifier = Modifier.widthIn(min = 44.dp),
            style = typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = item.name,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            style = typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = rate,
            style = typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
        )
        FavoriteButton(item, onToggleFavorite)
    }
}

@Composable
private fun FavoriteButton(item: RateItem, onClick: () -> Unit) {
    val icon = if (item.isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline
    val description = if (item.isFavorite) R.string.rates_remove_favorite else R.string.rates_add_favorite

    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description, item.code),
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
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
