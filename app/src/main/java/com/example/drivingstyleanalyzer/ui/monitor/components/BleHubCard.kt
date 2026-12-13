package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.services.ble.BleState
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.components.StatusChip
import com.example.drivingstyleanalyzer.ui.monitor.MonitorAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Car hub over BLE (Mock-IoT): scan, connect, disconnect. */
@Composable
fun BleHubCard(ble: BleState, onAction: (MonitorAction) -> Unit, modifier: Modifier = Modifier) {
    val look = ble.connection.look()
    AppCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.ble_title), Modifier.weight(1f), ble.connectedDevice?.name)
            StatusChip(stringResource(look.text), look.container, look.content)
        }
        if (ble.showProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onAction(MonitorAction.ScanClick) }, enabled = ble.canScan) {
                Text(stringResource(R.string.ble_scan))
            }
            OutlinedButton(onClick = { onAction(MonitorAction.DisconnectClick) }, enabled = ble.canDisconnect) {
                Text(stringResource(R.string.ble_disconnect))
            }
        }
        if (ble.devices.isEmpty() && !ble.isLinked) {
            Text(
                stringResource(R.string.ble_no_devices),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ble.devices.forEach { device ->
            BleDeviceRow(device, ble.canConnect, onConnect = { onAction(MonitorAction.ConnectClick(device)) })
        }
    }
}

@Preview
@Composable
private fun BleHubConnectedPreview() {
    val device = BleDevice("DriveHub-Mock", "00:11:22:33:44:55")
    DrivingStyleAnalyzerTheme { BleHubCard(BleState(ConnectionState.CONNECTED, listOf(device), device), onAction = {}) }
}

@Preview
@Composable
private fun BleHubEmptyPreview() {
    DrivingStyleAnalyzerTheme { BleHubCard(BleState(), onAction = {}) }
}
