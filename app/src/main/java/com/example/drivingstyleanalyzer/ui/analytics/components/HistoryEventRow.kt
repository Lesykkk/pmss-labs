package com.example.drivingstyleanalyzer.ui.analytics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.common.formatDateTime
import com.example.drivingstyleanalyzer.ui.common.label
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.IconBadge
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** One actuator event from Room: what happened, who triggered it, and whether it worked. */
@Composable
fun HistoryEventRow(event: ActuatorEvent, modifier: Modifier = Modifier) {
    val look = event.action.look()
    AppCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(look.icon, look.container, look.content, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(look.title), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(event.source.label()) + " · " + stringResource(event.result.label()),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (event.result == ActuatorResult.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(formatDateTime(event.timestampMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview
@Composable
private fun HistoryEventRowPreview() {
    DrivingStyleAnalyzerTheme { HistoryEventRow(PreviewSamples.event) }
}
