package com.example.drivingstyleanalyzer.services.actuators

import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import com.example.drivingstyleanalyzer.testutil.TestGraph
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActuatorServiceTest {
    private fun actions(graph: TestGraph) = graph.sensorDao.events.value.map { it.event.action }

    @Test
    fun firebaseCommandsSwitchTheTorch() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        val service = graph.actuators
        service.start()
        assertEquals(ControlStatus.LISTENING, service.state.value.controlStatus)

        graph.controlApi.flashlightValues.emit(null)
        assertEquals(ControlStatus.MISSING, service.state.value.controlStatus)
        graph.controlApi.flashlightValues.emit("on")
        assertTrue(service.state.value.flashlightOn)
        assertEquals(FlashlightSource.FIREBASE, service.state.value.flashlightSource)
        assertEquals(ControlStatus.READY, service.state.value.controlStatus)
        graph.controlApi.flashlightValues.emit(42)
        assertEquals(ControlStatus.INVALID, service.state.value.controlStatus)
        graph.controlApi.flashlightValues.emit(false)
        assertFalse(service.state.value.flashlightOn)
        assertEquals(ActuatorEventSource.FIREBASE, graph.sensorDao.events.value.last().event.source)
        service.start() // already listening: no second subscription
    }

    @Test
    fun firebaseErrorIsShownAsStatusWithoutCrash() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        graph.actuators.start()
        graph.controlApi.flashlightValues.emit(true)
        // A new graph whose control stream fails at once
        val failing = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        val service = ActuatorService(
            failing.device,
            com.example.drivingstyleanalyzer.repositories.control.ControlRepository(
                object : com.example.drivingstyleanalyzer.integrations.firebase.ControlApi {
                    override val flashlightValues = kotlinx.coroutines.flow.flow<Any?> { throw IllegalStateException("permission denied") }
                }
            ),
            failing.history, failing.errors, failing.clock, backgroundScope
        )
        service.start()
        assertEquals(ControlStatus.ERROR, service.state.value.controlStatus)
    }

    @Test
    fun stopTurnsTheTorchOff() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        graph.actuators.start()
        graph.actuators.setManualFlashlight(true)
        graph.actuators.stop()
        assertFalse(graph.actuators.state.value.flashlightOn)
        assertEquals(ControlStatus.INACTIVE, graph.actuators.state.value.controlStatus)
        assertEquals(listOf(true, false), graph.device.torch)
    }

    @Test
    fun failedTorchKeepsThePreviousState() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        graph.device.result = ActuatorResult.FAILED
        graph.actuators.setManualFlashlight(true)
        assertFalse(graph.actuators.state.value.flashlightOn)
        assertEquals(ActuatorResult.FAILED, graph.actuators.state.value.flashlightResult)
    }

    @Test
    fun manualVibrationIsLogged() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        graph.actuators.testVibration()
        assertEquals(1, graph.device.alarms)
        assertTrue(graph.actuators.state.value.manualVibration)
        assertEquals(listOf(ActuatorAction.TEST_VIBRATION), actions(graph))
    }

    @Test
    fun newBrakingOrTurnVibrates() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        val service = graph.actuators
        assertNull(service.onAnalysis(DrivingAnalysis(), DrivingAnalysis(), 1L))
        assertEquals(ActuatorAction.BRAKING_ALERT, service.onAnalysis(DrivingAnalysis(), DrivingAnalysis(brakingCount = 1), 1L)?.action)
        assertEquals(ActuatorAction.TURN_ALERT, service.onAnalysis(DrivingAnalysis(), DrivingAnalysis(turnCount = 1), 1L)?.action)
        assertEquals(
            ActuatorAction.COMBINED_ALERT,
            service.onAnalysis(DrivingAnalysis(), DrivingAnalysis(brakingCount = 1, turnCount = 1), 1L)?.action
        )
        assertEquals(3, graph.device.alarms)
        assertEquals(3, service.state.value.alertCount)
        assertEquals(DrivingAlert.BOTH, service.state.value.lastAlert)
    }

    @Test
    fun anomalyAndRulesAreCriticalEvents() = runTest(UnconfinedTestDispatcher()) {
        val graph = TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler))
        val service = graph.actuators
        service.onAnomaly(10L)
        service.onRule(SmartRule(1, action = RuleAction.VIBRATION), 20L)
        service.onRule(SmartRule(2, action = RuleAction.FLASHLIGHT), 30L)
        assertEquals(2, graph.device.alarms)
        assertEquals(listOf(true), graph.device.torch)
        assertTrue(service.state.value.flashlightOn)
        assertEquals(FlashlightSource.RULE, service.state.value.flashlightSource)
        assertEquals(DrivingAlert.RULE, service.state.value.lastAlert)
        assertEquals(3, service.state.value.alertCount)
        assertEquals(listOf(ActuatorAction.ANOMALY_ALERT, ActuatorAction.RULE_ALERT, ActuatorAction.RULE_ALERT), actions(graph))
    }
}
