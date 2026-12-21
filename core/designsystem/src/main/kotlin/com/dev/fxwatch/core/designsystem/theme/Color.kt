package com.dev.fxwatch.core.designsystem.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val FxWatchLightColors = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF05201C),
    background = Color(0xFFF4FBF8),
    onBackground = Color(0xFF161D1C),
    surface = Color(0xFFF4FBF8),
    surfaceContainer = Color(0xFFE9EFED),
    onSurface = Color(0xFF161D1C),
    onSurfaceVariant = Color(0xFF3F4947),
    outline = Color(0xFF6F7977),
    outlineVariant = Color(0xFFBEC9C6),
    error = Color(0xFFBA1A1A)
)

@Immutable
data class ExtendedColors(val success: Color)

internal val FxWatchExtendedColors = ExtendedColors(success = Color(0xFF146C2E))

val LocalExtendedColors = staticCompositionLocalOf { ExtendedColors(success = Color.Unspecified) }
