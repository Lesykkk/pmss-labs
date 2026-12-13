package com.example.drivingstyleanalyzer.ui.monitor

import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.TelemetryRecord
import com.example.drivingstyleanalyzer.models.TelemetryType
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.testutil.MainDispatcherRule
import com.example.drivingstyleanalyzer.testutil.TestGraph
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonitorViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun followsTheServicesAndSettings() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher, DrivingSettings(brakingThreshold = 4.5f))
        val viewModel = MonitorViewModel(graph.monitoring, graph.ble, graph.telemetry, graph.settings)
        assertEquals(4.5f, viewModel.state.value.brakingThreshold)

        graph.monitoring.start()
        graph.emit(count = 5)
        graph.emit(y = -7f, count = 20)
        assertEquals(StatusKind.BRAKING, viewModel.state.value.statusKind)
        assertEquals(1, viewModel.state.value.analysis.brakingCount)

        graph.settings.settings.value = DrivingSettings(turnThreshold = 6f)
        assertEquals(6f, viewModel.state.value.turnThreshold)
    }

    @Test
    fun bleActionsAndCounterReset() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        val viewModel = MonitorViewModel(graph.monitoring, graph.ble, graph.telemetry, graph.settings)
        val events = mutableListOf<MonitorEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(MonitorAction.ScanClick)
        advanceUntilIdle()
        val device = viewModel.state.value.ble.devices.single()
        viewModel.onAction(MonitorAction.ConnectClick(device))
        advanceUntilIdle()
        assertEquals(ConnectionState.CONNECTED, viewModel.state.value.ble.connection)
        viewModel.onAction(MonitorAction.DisconnectClick)
        assertEquals(ConnectionState.DISCONNECTED, viewModel.state.value.ble.connection)

        viewModel.onAction(MonitorAction.ResetClick)
        assertEquals(listOf<MonitorEvent>(MonitorEvent.CountersReset), events)
        assertEquals(BleDevice("DriveHub-Mock", "00:11:22:33:44:55"), device)
    }

    @Test
    fun offlineNoticeAfterTwoSeconds() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        val viewModel = MonitorViewModel(graph.monitoring, graph.ble, graph.telemetry, graph.settings)
        val events = mutableListOf<MonitorEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        graph.telemetry.save(TelemetryRecord(TelemetryType.BRAKING, Acceleration(), 1L), 0L)
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(events.isEmpty())
        advanceTimeBy(1_500)
        runCurrent()
        assertEquals(listOf<MonitorEvent>(MonitorEvent.CloudOffline), events)
    }
}
