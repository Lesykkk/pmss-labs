package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.testutil.TestGraph
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The whole chain: sensor → filter → analyzer / rules / AI → Room → Firebase → actuator + BLE hub. */
@OptIn(ExperimentalCoroutinesApi::class)
class MonitoringServiceTest {
    private fun TestScope.graph(settings: DrivingSettings = DrivingSettings(), sensor: Boolean = true) =
        TestGraph(backgroundScope, UnconfinedTestDispatcher(testScheduler), settings, sensor)

    private fun TestScope.connectHub(graph: TestGraph) {
        graph.ble.scan()
        advanceUntilIdle()
        graph.ble.connect(BleDevice("DriveHub-Mock", "00:11:22:33:44:55"))
        advanceUntilIdle()
    }

    private fun bleSent(graph: TestGraph) = graph.ble.state.value.log.map { it.message }.filter { it.startsWith("TX") }

    @Test
    fun calmDrivingIsStoredButRaisesNoAlarm() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.start()
        graph.emit(count = 100) // 2 s

        val state = graph.monitoring.state.value
        assertEquals(SensorStatus.ACTIVE, state.sensorStatus)
        assertEquals(0, state.analysis.brakingCount)
        assertEquals(0, graph.device.alarms)
        assertEquals(2, graph.sensorDao.samples.value.size) // once a second
        assertEquals(1, graph.telemetryDao.records.value.size) // acceleration every 5 s
    }

    @Test
    fun hardBrakingGoesThroughTheWholeChain() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        connectHub(graph)
        graph.telemetryApi.connected.value = true
        graph.monitoring.start()
        graph.emit(count = 10)
        graph.emit(y = -5f, count = 20)

        val state = graph.monitoring.state.value
        assertEquals(1, state.analysis.brakingCount)
        assertTrue(state.analysis.isBraking)
        assertEquals(1, graph.device.alarms)
        assertEquals(ActuatorAction.BRAKING_ALERT, graph.sensorDao.events.value.single().event.action)
        assertTrue(graph.sensorDao.samples.value.any { it.actionTriggered })
        assertTrue(graph.telemetryApi.written.any { it.type == "BRAKING" })
        assertTrue(bleSent(graph).any { "BRAKING:1" in it })
    }

    @Test
    fun noiseFilterSuppressesASingleSpike() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.start()
        graph.emit(count = 10)
        graph.emit(y = -6f) // one noisy sample: filtered value ≈ 9.8 − 0.3·15.8 = 5.1
        graph.emit(count = 10)
        assertEquals(0, graph.monitoring.state.value.analysis.brakingCount)
        assertEquals(0, graph.device.alarms)
    }

    @Test
    fun smartRuleFiresVibrationBleAndCloud() = runTest(UnconfinedTestDispatcher()) {
        val rule = SmartRule(1, RuleAxis.Z, 12f, RuleAction.VIBRATION_AND_BLE)
        val graph = graph(DrivingSettings(rules = listOf(rule)))
        connectHub(graph)
        graph.telemetryApi.connected.value = true
        graph.monitoring.start()
        graph.emit(count = 5)
        graph.emit(z = 25f, count = 15)

        assertEquals(1, graph.monitoring.state.value.analysis.anomalyCount)
        assertTrue(graph.device.alarms >= 1)
        assertTrue(graph.sensorDao.events.value.any { it.event.action == ActuatorAction.RULE_ALERT })
        assertTrue(graph.telemetryApi.written.any { it.type == "RULE" })
        assertTrue(bleSent(graph).any { "ALERT:RULE:Z>12.0" in it })
    }

    @Test
    fun flashlightRuleDoesNotTalkToTheHub() = runTest(UnconfinedTestDispatcher()) {
        val rule = SmartRule(1, RuleAxis.X, 5f, RuleAction.FLASHLIGHT)
        val graph = graph(DrivingSettings(turnThreshold = 15f, rules = listOf(rule)))
        connectHub(graph)
        graph.monitoring.start()
        graph.emit(x = 8f, count = 20)
        assertEquals(listOf(true), graph.device.torch)
        assertTrue(bleSent(graph).none { "RULE" in it })
    }

    @Test
    fun aiAnomalyIsACriticalEvent() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        connectHub(graph)
        graph.classifier.style = DrivingStyle.ANOMALY
        graph.classifier.confidence = 0.93f
        graph.monitoring.start()
        graph.emit(count = 60)

        assertEquals(1, graph.monitoring.state.value.analysis.anomalyCount)
        assertTrue(graph.sensorDao.events.value.any { it.event.action == ActuatorAction.ANOMALY_ALERT })
        assertTrue(graph.telemetryDao.records.value.any { it.type == "ANOMALY" })
        assertTrue(bleSent(graph).any { "ALERT:ANOMALY:93" in it })
    }

    @Test
    fun aggressiveStyleRecordsHistoryFaster() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.classifier.style = DrivingStyle.AGGRESSIVE
        graph.monitoring.start()
        graph.emit(count = 150) // 3 s: 1 s fills the model window, then 2 s at 5 records per second
        assertTrue(graph.sensorDao.samples.value.size >= 9)
    }

    @Test
    fun thresholdsFollowTheSettings() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph(DrivingSettings(brakingThreshold = 8f))
        graph.monitoring.start()
        graph.emit(y = -5f, count = 30)
        assertEquals(0, graph.monitoring.state.value.analysis.brakingCount)

        graph.settings.settings.value = DrivingSettings(brakingThreshold = 4f)
        graph.emit(y = -5f, count = 5)
        assertEquals(1, graph.monitoring.state.value.analysis.brakingCount)
    }

    @Test
    fun invalidSamplesAreIgnored() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.start()
        graph.emit(x = Float.NaN, count = 5)
        graph.emit(y = Float.NEGATIVE_INFINITY, count = 5)
        assertEquals(SensorStatus.WAITING, graph.monitoring.state.value.sensorStatus)
        assertTrue(graph.sensorDao.samples.value.isEmpty())
    }

    @Test
    fun missingSensorIsReportedAndNeverStarted() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph(sensor = false)
        graph.monitoring.start()
        assertEquals(SensorStatus.MISSING, graph.monitoring.state.value.sensorStatus)
        assertEquals(0, graph.sensor.subscriptions)
        graph.monitoring.stop()
        assertEquals(SensorStatus.MISSING, graph.monitoring.state.value.sensorStatus)
    }

    @Test
    fun sensorFailureShowsGenericMessage() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { graph.errors.messages.collect { messages += it } }
        graph.sensor.failure = IllegalStateException("sensor died")
        graph.monitoring.start()
        graph.emit()
        assertEquals(SensorStatus.ERROR, graph.monitoring.state.value.sensorStatus)
        assertEquals(listOf(UserMessage.GENERIC), messages)
    }

    @Test
    fun userPauseSurvivesAppResume() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.start()
        graph.monitoring.setUserPaused(true)
        assertEquals(SensorStatus.PAUSED, graph.monitoring.state.value.sensorStatus)
        assertTrue(graph.monitoring.state.value.userPaused)

        graph.monitoring.stop()
        graph.monitoring.start() // activity resumed, but the user paused
        graph.emit(count = 10)
        assertEquals(SensorStatus.PAUSED, graph.monitoring.state.value.sensorStatus)

        graph.monitoring.setUserPaused(false)
        graph.emit(count = 2)
        assertEquals(SensorStatus.ACTIVE, graph.monitoring.state.value.sensorStatus)
    }

    @Test
    fun resumeWhileInBackgroundWaitsForTheScreen() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.setUserPaused(true)
        graph.monitoring.setUserPaused(false) // app not visible yet
        assertEquals(0, graph.sensor.subscriptions)
        graph.monitoring.start()
        graph.monitoring.start() // second start does not subscribe twice
        assertEquals(1, graph.sensor.subscriptions)
    }

    @Test
    fun resetClearsCounters() = runTest(UnconfinedTestDispatcher()) {
        val graph = graph()
        graph.monitoring.start()
        graph.emit(count = 5)
        graph.emit(x = 6f, count = 20)
        assertEquals(1, graph.monitoring.state.value.analysis.turnCount)
        graph.monitoring.resetCounts()
        assertEquals(0, graph.monitoring.state.value.analysis.turnCount)
        assertFalse(graph.monitoring.state.value.analysis.isBraking)
    }
}
