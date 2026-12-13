package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetrySync
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.StatusChip
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** "Firebase · …" and "BLE · …" status pills. */
@Composable
fun ConnectionChips(sync: TelemetrySync, ble: ConnectionState, modifier: Modifier = Modifier) {
    val cloud = sync.status.look()
    val hub = ble.look()
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val pending = if (sync.pendingCount > 0) " · ${sync.pendingCount}" else ""
        StatusChip(stringResource(R.string.chip_firebase, stringResource(cloud.text)) + pending, cloud.container, cloud.content)
        StatusChip(stringResource(R.string.chip_ble, stringResource(hub.text)), hub.container, hub.content)
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionChipsPreview() {
    DrivingStyleAnalyzerTheme { ConnectionChips(TelemetrySync(connected = false, pendingCount = 7), ConnectionState.CONNECTED) }
}
