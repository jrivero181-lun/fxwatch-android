package com.dev.fxwatch.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun FxWatchTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtendedColors provides FxWatchExtendedColors) {
        MaterialTheme(
            colorScheme = FxWatchLightColors,
            typography = FxWatchTypography,
            shapes = FxWatchShapes,
            content = content
        )
    }
}

object FxWatchTheme {
    val extendedColors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
