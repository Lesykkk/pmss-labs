package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.services.ble.LogEntry
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.common.formatTime
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

private const val VISIBLE_LINES = 12

@Composable
fun BleLogCard(log: List<LogEntry>, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        SectionTitle(stringResource(R.string.ble_log_title))
        if (log.isEmpty()) {
            Text(
                stringResource(R.string.ble_log_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        log.takeLast(VISIBLE_LINES).asReversed().forEach { entry ->
            Text(
                "${formatTime(entry.timestampMs)}  ${entry.message}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Preview
@Composable
private fun BleLogCardPreview() {
    DrivingStyleAnalyzerTheme { BleLogCard(PreviewSamples.log) }
}
