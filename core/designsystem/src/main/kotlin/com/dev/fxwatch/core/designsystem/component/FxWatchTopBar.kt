package com.dev.fxwatch.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.R
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme

// TopAppBar already insets its slots by 16 dp; 4 dp more gives the 20 dp margin of the design.
private val ExtraStartPadding = 4.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FxWatchTopBar(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    TopAppBar(
        title = {
            Text(
                text = title,
                modifier = if (onBack == null) Modifier.padding(start = ExtraStartPadding) else Modifier,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.padding(start = ExtraStartPadding)) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun FxWatchTopBarPreview() {
    FxWatchTheme {
        FxWatchTopBar(title = "Tasas de hoy")
    }
}

@Preview(showBackground = true)
@Composable
private fun FxWatchTopBarWithBackPreview() {
    FxWatchTheme {
        FxWatchTopBar(title = "USD / COP", onBack = {})
    }
}
