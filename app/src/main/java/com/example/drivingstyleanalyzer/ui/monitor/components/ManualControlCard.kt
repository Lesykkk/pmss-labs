package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.services.actuators.ActuatorState
import com.example.drivingstyleanalyzer.services.actuators.ControlStatus
import com.example.drivingstyleanalyzer.services.actuators.DrivingAlert
import com.example.drivingstyleanalyzer.services.actuators.FlashlightSource
import com.example.drivingstyleanalyzer.ui.monitor.MonitorAction

@Composable
fun ManualControlCard(state: ActuatorState, onAction: (MonitorAction) -> Unit) {
    val flashlightLabel = stringResource(R.string.actuator_flashlight)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.actuator_title), style = MaterialTheme.typography.titleMedium)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(if (state.flashlightOn) R.string.actuator_on else R.string.actuator_off))
                Switch(
                    checked = state.flashlightOn,
                    onCheckedChange = { onAction(MonitorAction.SetFlashlight(it)) },
                    modifier = Modifier.semantics { contentDescription = flashlightLabel }
                )
            }
            when (state.flashlightResult) {
                ActuatorResult.SIMULATED -> Text(stringResource(R.string.actuator_virtual))
                ActuatorResult.FAILED -> Text(
                    stringResource(R.string.actuator_torch_error),
                    color = MaterialTheme.colorScheme.error
                )
                else -> Unit
            }
            val source = when (state.flashlightSource) {
                FlashlightSource.MANUAL -> R.string.actuator_manual
                FlashlightSource.FIREBASE -> R.string.actuator_firebase
                null -> null
            }
            if (source != null) Text(stringResource(source))

            val controlStatus = when (state.controlStatus) {
                ControlStatus.INACTIVE -> null
                ControlStatus.LISTENING -> R.string.actuator_cloud_listening
                ControlStatus.MISSING -> R.string.actuator_cloud_missing
                ControlStatus.READY -> R.string.actuator_cloud_ready
                ControlStatus.INVALID -> R.string.actuator_cloud_invalid
                ControlStatus.ERROR -> R.string.actuator_cloud_error
            }
            if (controlStatus != null) Text(stringResource(controlStatus))

            Button(onClick = { onAction(MonitorAction.TestVibration) }) {
                Text(stringResource(R.string.actuator_test_vibration))
            }
            val vibration = when (state.vibrationResult) {
                ActuatorResult.APPLIED -> R.string.actuator_vibration_sent
                ActuatorResult.SIMULATED -> R.string.actuator_vibration_simulated
                ActuatorResult.FAILED -> R.string.actuator_vibration_failed
                null -> null
            }
            if (vibration != null) {
                val label = if (state.manualVibration) R.string.actuator_manual_vibration else R.string.actuator_auto_vibration
                Text(stringResource(label, stringResource(vibration)))
            }
            state.lastAlert?.let { alert ->
                val label = when (alert) {
                    DrivingAlert.BRAKING -> R.string.status_braking
                    DrivingAlert.TURN -> R.string.status_turn
                    DrivingAlert.BOTH -> R.string.status_both
                    DrivingAlert.ANOMALY -> R.string.ai_anomaly_alert
                }
                Text(stringResource(R.string.actuator_alerts, state.alertCount, stringResource(label)))
            }
        }
    }
}
