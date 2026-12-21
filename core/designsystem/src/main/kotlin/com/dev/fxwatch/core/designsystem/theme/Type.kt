package com.dev.fxwatch.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dev.fxwatch.core.designsystem.R

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

private fun TextStyle.withInter() = copy(fontFamily = Inter)

internal val FxWatchTypography = Typography().run {
    copy(
        displayLarge = displayLarge.withInter(),
        displayMedium = displayMedium.withInter(),
        displaySmall = displaySmall.withInter().copy(
            fontSize = 34.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = headlineLarge.withInter(),
        headlineMedium = headlineMedium.withInter(),
        headlineSmall = headlineSmall.withInter().copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.withInter(),
        titleMedium = titleMedium.withInter().copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        titleSmall = titleSmall.withInter().copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        bodyLarge = bodyLarge.withInter(),
        bodyMedium = bodyMedium.withInter().copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
        bodySmall = bodySmall.withInter(),
        labelLarge = labelLarge.withInter(),
        labelMedium = labelMedium.withInter(),
        labelSmall = labelSmall.withInter()
    )
}
