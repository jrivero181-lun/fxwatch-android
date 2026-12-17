package com.dev.fxwatch.feature.rates

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme

@Composable
internal fun WarningBanner(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) { Text(stringResource(R.string.rates_retry)) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WarningBannerPreview() {
    FxWatchTheme {
        WarningBanner(message = "Mostrando tasas guardadas. Sin conexión. Comprueba tu red.", onRetry = {})
    }
}
