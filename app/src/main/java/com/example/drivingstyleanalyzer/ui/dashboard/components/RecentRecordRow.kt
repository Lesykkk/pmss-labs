package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.common.SampleLook
import com.example.drivingstyleanalyzer.ui.common.formatTime
import com.example.drivingstyleanalyzer.ui.common.label
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.IconBadge
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun RecentRecordRow(record: RecentRecord, modifier: Modifier = Modifier) {
    val look = when (record) {
        is RecentRecord.Event -> record.event.action.look()
        is RecentRecord.Sample -> SampleLook
    }
    val details = when (record) {
        is RecentRecord.Event -> stringResource(record.event.source.label()) + " · " + stringResource(record.event.result.label())
        is RecentRecord.Sample -> with(record.acceleration) { stringResource(R.string.record_values, x, y, z) }
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(look.icon, look.container, look.content)
        Column(Modifier.weight(1f)) {
            Text(stringResource(look.title), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(formatTime(record.timestampMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
private fun RecentRecordRowPreview() {
    DrivingStyleAnalyzerTheme { Column { PreviewSamples.recent.take(2).forEach { RecentRecordRow(it) } } }
}
