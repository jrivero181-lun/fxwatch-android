package com.dev.fxwatch.feature.rates.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.fxwatch.core.designsystem.theme.FxWatchTheme
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.feature.rates.R
import com.dev.fxwatch.feature.rates.formatRate
import com.dev.fxwatch.feature.rates.previewPoints

/** Needs at least two [points]. */
@Composable
internal fun RateChart(points: List<RatePoint>, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val min = remember(points, locale) { points.minOf { it.rate }.formatRate(locale) }
    val max = remember(points, locale) { points.maxOf { it.rate }.formatRate(locale) }
    val fractions = remember(points) { points.toFractions() }
    val description = stringResource(R.string.rate_chart_description, min, max)
    val colors = MaterialTheme.colorScheme
    val color = colors.primary

    Column(
        modifier = modifier
            .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChartLabel(stringResource(R.string.rate_chart_max, max))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .semantics { contentDescription = description }
        ) {
            val path = Path()
            fractions.forEachIndexed { index, point ->
                val x = point.x * size.width
                val y = point.y * size.height
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        ChartLabel(stringResource(R.string.rate_chart_min, min))
    }
}

@Composable
private fun ChartLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Position of each point from 0 to 1, with y growing downwards.
private fun List<RatePoint>.toFractions(): List<Offset> {
    val start = first().date.toEpochDay()
    val days = (last().date.toEpochDay() - start).coerceAtLeast(1).toFloat()
    val max = maxOf { it.rate }
    val range = (max - minOf { it.rate }).toFloat()
    return map { point ->
        Offset(
            x = (point.date.toEpochDay() - start) / days,
            y = if (range == 0f) 1f / 2 else (max - point.rate).toFloat() / range
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RateChartPreview() {
    FxWatchTheme {
        RateChart(points = previewPoints)
    }
}
