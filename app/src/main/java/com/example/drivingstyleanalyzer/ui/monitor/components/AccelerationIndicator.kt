package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.services.monitoring.NoiseFilter
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import kotlin.math.min

private const val MAX_ACCELERATION = 10f

/** "Bubble level": the X/Y projection of the filtered acceleration, scale ±10 m/s². */
@Composable
fun AccelerationIndicator(acceleration: Acceleration, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.indicator_title)
    AppCard(modifier) {
        SectionTitle(stringResource(R.string.indicator_title))
        Canvas(Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) / 2f - 12.dp.toPx()
            val grid = colors.outlineVariant
            drawCircle(colors.primaryContainer.copy(alpha = 0.45f), radius, center)
            drawCircle(grid, radius, center, style = Stroke(1.dp.toPx()))
            drawCircle(grid, radius / 2f, center, style = Stroke(1.dp.toPx()))
            drawLine(grid, center - Offset(radius, 0f), center + Offset(radius, 0f))
            drawLine(grid, center - Offset(0f, radius), center + Offset(0f, radius))
            val position = center + Offset(
                acceleration.x.coerceIn(-MAX_ACCELERATION, MAX_ACCELERATION) / MAX_ACCELERATION * radius,
                -acceleration.y.coerceIn(-MAX_ACCELERATION, MAX_ACCELERATION) / MAX_ACCELERATION * radius
            )
            drawLine(colors.primary, center, position, strokeWidth = 2.dp.toPx())
            drawCircle(colors.primary.copy(alpha = 0.18f), 18.dp.toPx(), position)
            drawCircle(colors.primary, 8.dp.toPx(), position)
        }
        Text(
            stringResource(R.string.indicator_caption, NoiseFilter.DEFAULT_ALPHA.toString().replace('.', ',')),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun AccelerationIndicatorPreview() {
    DrivingStyleAnalyzerTheme { AccelerationIndicator(Acceleration(2.4f, 5.1f, 0.8f)) }
}
