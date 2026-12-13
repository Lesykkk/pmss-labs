package com.example.drivingstyleanalyzer.ui.analytics.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.ui.analytics.AccelerationAxis
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Chart of the stored (filtered) samples with an axis switch. */
@Composable
fun AccelerationCard(
    samples: List<HistorySample>,
    axis: AccelerationAxis,
    onSelectAxis: (AccelerationAxis) -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier) {
        SectionTitle(stringResource(R.string.history_acceleration), subtitle = stringResource(R.string.history_acceleration_subtitle))
        AxisSelector(axis, onSelectAxis)
        when (samples.size) {
            0 -> Text(stringResource(R.string.history_no_samples), color = MaterialTheme.colorScheme.onSurfaceVariant)
            1 -> Text(stringResource(R.string.history_waiting_for_samples), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> AccelerationHistoryChart(samples, axis)
        }
        samples.lastOrNull()?.let { sample ->
            Text(
                stringResource(R.string.history_latest_value, axis.valueOf(sample.acceleration)),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Preview
@Composable
private fun AccelerationCardEmptyPreview() {
    DrivingStyleAnalyzerTheme { AccelerationCard(emptyList(), AccelerationAxis.Y, onSelectAxis = {}) }
}

@Preview
@Composable
private fun AccelerationCardPreview() {
    DrivingStyleAnalyzerTheme { AccelerationCard(PreviewSamples.samples, AccelerationAxis.X, onSelectAxis = {}) }
}
