package com.example.drivingstyleanalyzer.ui.monitor

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.monitor.components.AccelerationIndicator
import com.example.drivingstyleanalyzer.ui.monitor.components.AiInsightsCard
import com.example.drivingstyleanalyzer.ui.monitor.components.BleControlCard
import com.example.drivingstyleanalyzer.ui.monitor.components.BleLogCard
import com.example.drivingstyleanalyzer.ui.monitor.components.CloudSyncCard
import com.example.drivingstyleanalyzer.ui.monitor.components.DrivingStatusCard
import com.example.drivingstyleanalyzer.ui.monitor.components.EventCountersCard
import com.example.drivingstyleanalyzer.ui.monitor.components.ManualControlCard
import com.example.drivingstyleanalyzer.ui.monitor.components.SensorReadingsCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun MonitorScreen(vm: MonitorViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val countersResetMessage = stringResource(R.string.counters_reset)

    val offlineMessage = stringResource(R.string.cloud_offline_message)

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                MonitorEvent.CountersReset ->
                    Toast.makeText(context, countersResetMessage, Toast.LENGTH_SHORT).show()
                MonitorEvent.CloudOffline ->
                    Toast.makeText(context, offlineMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    MonitorContent(state = state, onAction = vm::onAction, modifier = modifier)
}

@Composable
fun MonitorContent(state: MonitorState, onAction: (MonitorAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { DrivingStatusCard(state.statusKind, state.isWarning) }
        item { AiInsightsCard(state.ai) }
        item { ManualControlCard(state.actuators, onAction) }
        item { CloudSyncCard(state.sync) }
        item { SensorReadingsCard(state.acceleration) }
        item { AccelerationIndicator(state.acceleration) }
        item { EventCountersCard(state.analysis, onReset = { onAction(MonitorAction.ResetClick) }) }
        item { BleControlCard(state.ble, onAction) }
        item { BleLogCard(state.ble.log) }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonitorPreview() {
    DrivingStyleAnalyzerTheme {
        MonitorContent(state = MonitorState(), onAction = {})
    }
}
