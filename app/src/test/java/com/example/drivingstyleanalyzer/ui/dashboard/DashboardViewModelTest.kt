package com.example.drivingstyleanalyzer.ui.dashboard

import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.services.ai.AiStatus
import com.example.drivingstyleanalyzer.services.monitoring.SensorStatus
import com.example.drivingstyleanalyzer.testutil.MainDispatcherRule
import com.example.drivingstyleanalyzer.testutil.TestGraph
import com.example.drivingstyleanalyzer.ui.main.AppTab
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun TestScope.setup(): Pair<TestGraph, DashboardViewModel> {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        val viewModel = DashboardViewModel(
            graph.monitoring, graph.actuators, graph.ai, graph.ble, graph.telemetry, graph.history, graph.errors
        )
        return graph to viewModel
    }

    @Test
    fun showsModelStateAndLastFiveRecords() = runTest(main.dispatcher) {
        val (graph, viewModel) = setup()
        graph.classifier.style = DrivingStyle.AGGRESSIVE
        graph.monitoring.start()
        graph.emit(count = 400) // 8 s

        val state = viewModel.state.value
        assertEquals(AiStatus.ACTIVE, state.ai.status)
        assertEquals(DrivingStyle.AGGRESSIVE, state.ai.insight?.style)
        assertEquals(SensorStatus.ACTIVE, state.sensorStatus)
        assertEquals(5, state.recent.size)
        assertEquals(state.recent.sortedByDescending { it.timestampMs }, state.recent)
    }

    @Test
    fun quickButtons() = runTest(main.dispatcher) {
        val (graph, viewModel) = setup()
        viewModel.onAction(DashboardAction.ToggleFlashlight)
        assertTrue(viewModel.state.value.flashlightOn)
        viewModel.onAction(DashboardAction.ToggleFlashlight)
        assertFalse(viewModel.state.value.flashlightOn)

        viewModel.onAction(DashboardAction.Vibrate)
        assertEquals(1, graph.device.alarms)
        assertTrue(viewModel.state.value.recent.any { it is RecentRecord.Event && it.event.action == ActuatorAction.TEST_VIBRATION })

        graph.monitoring.start()
        viewModel.onAction(DashboardAction.TogglePause)
        assertTrue(viewModel.state.value.paused)
        assertEquals(SensorStatus.PAUSED, viewModel.state.value.sensorStatus)
        viewModel.onAction(DashboardAction.TogglePause)
        assertFalse(viewModel.state.value.paused)
    }

    @Test
    fun navigationAndConnectionChips() = runTest(main.dispatcher) {
        val (graph, viewModel) = setup()
        val events = mutableListOf<DashboardEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        viewModel.onAction(DashboardAction.OpenHistory)
        viewModel.onAction(DashboardAction.OpenSettings)
        assertEquals(listOf(DashboardEvent.Navigate(AppTab.ANALYTICS), DashboardEvent.Navigate(AppTab.SETTINGS)), events)

        assertFalse(viewModel.state.value.bleLinked)
        graph.ble.connect(BleDevice("DriveHub-Mock", "00:11:22:33:44:55"))
        advanceUntilIdle()
        assertEquals(ConnectionState.CONNECTED, viewModel.state.value.ble)
        assertTrue(viewModel.state.value.bleLinked)

        graph.telemetryApi.connected.value = true
        assertTrue(viewModel.state.value.sync.connected)
    }

    @Test
    fun brokenHistoryDoesNotCrash() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        graph.sensorDao.readFailure = IllegalStateException("db closed")
        val viewModel = DashboardViewModel(
            graph.monitoring, graph.actuators, graph.ai, graph.ble, graph.telemetry, graph.history, graph.errors
        )
        assertTrue(viewModel.state.value.recent.isEmpty())
    }
}
