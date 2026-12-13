package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetrySync
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.components.StatusChip
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Firebase connection and the Room outbox (records still waiting for the network). */
@Composable
fun CloudSyncCard(sync: TelemetrySync, modifier: Modifier = Modifier) {
    val look = sync.status.look()
    AppCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.cloud_title), Modifier.weight(1f))
            StatusChip(stringResource(look.text), look.container, look.content)
        }
        Text(
            stringResource(R.string.cloud_counts, sync.pendingCount, sync.confirmedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun CloudSyncPendingPreview() {
    DrivingStyleAnalyzerTheme { CloudSyncCard(TelemetrySync(connected = false, pendingCount = 14, confirmedCount = 40)) }
}
