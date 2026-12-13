package com.example.drivingstyleanalyzer.ui.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.services.ble.BleState
import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import com.example.drivingstyleanalyzer.services.monitoring.SensorStatus
import com.example.drivingstyleanalyzer.ui.common.LocalSnackbarHostState
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.components.ScreenHeader
import com.example.drivingstyleanalyzer.ui.monitor.components.AccelerationIndicator
import com.example.drivingstyleanalyzer.ui.monitor.components.AxisTilesRow
import com.example.drivingstyleanalyzer.ui.monitor.components.BleHubCard
import com.example.drivingstyleanalyzer.ui.monitor.components.BleLogCard
import com.example.drivingstyleanalyzer.ui.monitor.components.CloudSyncCard
import com.example.drivingstyleanalyzer.ui.monitor.components.DrivingStatusCard
import com.example.drivingstyleanalyzer.ui.monitor.components.EventCountersCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun MonitorScreen(modifier: Modifier = Modifier, viewModel: MonitorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHostState.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val text = when (event) {
                MonitorEvent.CountersReset -> R.string.counters_reset
                MonitorEvent.CloudOffline -> R.string.cloud_offline_message
            }
            snackbar.showSnackbar(context.getString(text))
        }
    }

    MonitorContent(state = state, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun MonitorContent(state: MonitorState, onAction: (MonitorAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(stringResource(R.string.app_title), stringResource(R.string.tab_monitor)) }
        item { DrivingStatusCard(state.statusKind, state.isWarning, state.brakingThreshold, state.turnThreshold) }
        item { AxisTilesRow(state.acceleration) }
        item { AccelerationIndicator(state.acceleration) }
        item { EventCountersCard(state.analysis, onReset = { onAction(MonitorAction.ResetClick) }) }
        item { BleHubCard(state.ble, onAction) }
        item { CloudSyncCard(state.sync) }
        item { BleLogCard(state.ble.log) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8, heightDp = 1400)
@Composable
private fun MonitorPreview() {
    val device = BleDevice("DriveHub-Mock", "00:11:22:33:44:55")
    DrivingStyleAnalyzerTheme {
        MonitorContent(
            state = MonitorState(
                acceleration = Acceleration(-0.4f, -3.6f, 0.8f),
                analysis = DrivingAnalysis(isBraking = true, brakingCount = 3, turnCount = 1, anomalyCount = 1),
                sensorStatus = SensorStatus.ACTIVE,
                ble = BleState(ConnectionState.CONNECTED, listOf(device), device, PreviewSamples.log)
            ),
            onAction = {}
        )
    }
}
