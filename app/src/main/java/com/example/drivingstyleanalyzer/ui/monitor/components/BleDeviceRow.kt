package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.ui.components.IconBadge
import com.example.drivingstyleanalyzer.ui.theme.Blue
import com.example.drivingstyleanalyzer.ui.theme.BlueContainer
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun BleDeviceRow(device: BleDevice, canConnect: Boolean, onConnect: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(Icons.Rounded.Bluetooth, BlueContainer, Blue)
        Column(Modifier.weight(1f)) {
            Text(device.name, style = MaterialTheme.typography.bodyLarge)
            Text(device.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FilledTonalButton(onClick = onConnect, enabled = canConnect) { Text(stringResource(R.string.ble_connect)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun BleDeviceRowPreview() {
    DrivingStyleAnalyzerTheme { BleDeviceRow(BleDevice("DriveHub-Mock", "00:11:22:33:44:55"), canConnect = true, onConnect = {}) }
}
