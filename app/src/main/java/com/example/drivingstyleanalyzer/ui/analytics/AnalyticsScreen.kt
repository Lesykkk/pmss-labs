package com.example.drivingstyleanalyzer.ui.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.ui.analytics.components.AccelerationHistoryChart
import com.example.drivingstyleanalyzer.ui.analytics.components.AccelerationAxis
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun AnalyticsScreen(viewModel: SensorViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writeFailed by viewModel.writeFailed.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (writeFailed) {
            item {
                Text(stringResource(R.string.history_write_error), color = MaterialTheme.colorScheme.error)
            }
        }
        when (val current = state) {
            AnalyticsState.Loading -> item { CircularProgressIndicator() }
            AnalyticsState.Error -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.history_read_error), color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::retry) { Text(stringResource(R.string.history_retry)) }
                }
            }
            is AnalyticsState.Ready -> {
                item { AccelerationCard(current.samples) }
                item { Text(stringResource(R.string.history_events), style = MaterialTheme.typography.titleLarge) }
                if (current.events.isEmpty()) {
                    item { Text(stringResource(R.string.history_no_events)) }
                }
                items(current.events, key = { it.id }) { EventCard(it.event) }
            }
        }
    }
}

@Composable
private fun AccelerationCard(samples: List<HistorySample>) {
    var axis by rememberSaveable { mutableStateOf(AccelerationAxis.Y) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.history_acceleration), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccelerationAxis.entries.forEach { option ->
                    FilterChip(
                        selected = axis == option,
                        onClick = { axis = option },
                        label = { Text(stringResource(R.string.history_axis, option.name)) }
                    )
                }
            }
            when (samples.size) {
                0 -> Text(stringResource(R.string.history_no_samples))
                1 -> Text(stringResource(R.string.history_waiting_for_samples))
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
}

@Composable
private fun EventCard(event: ActuatorEvent) {
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT, FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault())
    }
    val title = when (event.action) {
        ActuatorAction.BRAKING_ALERT -> R.string.status_braking
        ActuatorAction.TURN_ALERT -> R.string.status_turn
        ActuatorAction.COMBINED_ALERT -> R.string.status_both
        ActuatorAction.ANOMALY_ALERT -> R.string.ai_anomaly_alert
        ActuatorAction.TEST_VIBRATION -> R.string.actuator_test_vibration
        ActuatorAction.FLASHLIGHT_ON -> R.string.history_flashlight_on
        ActuatorAction.FLASHLIGHT_OFF -> R.string.history_flashlight_off
    }
    val source = when (event.source) {
        ActuatorEventSource.DRIVING -> R.string.history_source_driving
        ActuatorEventSource.MANUAL -> R.string.actuator_manual
        ActuatorEventSource.FIREBASE -> R.string.actuator_firebase
    }
    val result = when (event.result) {
        ActuatorResult.APPLIED -> R.string.actuator_vibration_sent
        ActuatorResult.SIMULATED -> R.string.actuator_vibration_simulated
        ActuatorResult.FAILED -> R.string.actuator_vibration_failed
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(dateFormatter.format(Instant.ofEpochMilli(event.timestampMs)))
            Text(
                stringResource(R.string.history_event_details, stringResource(source), stringResource(result)),
                color = if (event.result == ActuatorResult.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
