package com.example.drivingstyleanalyzer.ui.main

import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.monitoring.SensorStatus
import com.example.drivingstyleanalyzer.testutil.MainDispatcherRule
import com.example.drivingstyleanalyzer.testutil.TestGraph
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun lifecycleStartsAndStopsMonitoring() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        val viewModel = MainViewModel(graph.monitoring, graph.errors)
        viewModel.onAction(MainAction.Start)
        graph.emit()
        assertEquals(SensorStatus.ACTIVE, graph.monitoring.state.value.sensorStatus)
        viewModel.onAction(MainAction.Stop)
        assertEquals(SensorStatus.PAUSED, graph.monitoring.state.value.sensorStatus)
    }

    @Test
    fun tabsAndMessages() = runTest(main.dispatcher) {
        val graph = TestGraph(backgroundScope, main.dispatcher)
        val viewModel = MainViewModel(graph.monitoring, graph.errors)
        val events = mutableListOf<MainEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        assertEquals(AppTab.DASHBOARD, viewModel.state.value.tab)
        viewModel.onAction(MainAction.SelectTab(AppTab.SETTINGS))
        assertEquals(AppTab.SETTINGS, viewModel.state.value.tab)

        graph.errors.report("Test", "boom", IllegalStateException())
        assertEquals(listOf<MainEvent>(MainEvent.ShowMessage(UserMessage.GENERIC)), events)
    }
}
