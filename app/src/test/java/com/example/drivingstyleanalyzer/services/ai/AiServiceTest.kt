package com.example.drivingstyleanalyzer.services.ai

import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.testutil.FakeClassifier
import com.example.drivingstyleanalyzer.testutil.FakeSettings
import javax.inject.Provider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiServiceTest {
    private var timeNs = 0L

    private val settings = FakeSettings()
    private val errors = ErrorReporter()

    private fun TestScope.service(classifier: FakeClassifier): AiService {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return AiService(Provider { classifier }, settings, errors, TestScope(dispatcher), dispatcher)
    }

    /** Feeds samples at 50 Hz (every 20 ms), like SENSOR_DELAY_GAME. */
    private fun AiService.feed(count: Int, x: Float = 0f) = repeat(count) {
        onSample(AccelerometerSample(x, 9.81f, 0f, timeNs))
        timeNs += 20_000_000L
    }

    @Test
    fun waitsForFullWindowBeforeFirstInference() = runTest {
        val classifier = FakeClassifier()
        val ai = service(classifier)
        ai.feed(30) // 0.6 s at 50 Hz -> 12-13 samples at 20 Hz
        assertEquals(AiStatus.COLLECTING, ai.state.value.status)
        assertTrue(classifier.windows.isEmpty())

        ai.feed(25)
        assertEquals(AiStatus.ACTIVE, ai.state.value.status)
        assertEquals(1, classifier.windows.size)
        assertEquals(20 * 3, classifier.windows.first().size)
    }

    @Test
    fun downsamplesToTwentyHertzAndRunsEveryFiveSamples() = runTest {
        val classifier = FakeClassifier()
        val ai = service(classifier)
        ai.feed(250) // 5 s of sensor data -> 100 samples at 20 Hz
        // First inference after 20 samples, then one per 5 new samples: 1 + (100 - 20) / 5 = 17
        assertEquals(17, classifier.windows.size)
        assertEquals(17, ai.state.value.inferenceCount)
    }

    @Test
    fun windowIsPassedOldestFirst() = runTest {
        val classifier = FakeClassifier()
        val ai = service(classifier)
        repeat(20) { i ->
            ai.onSample(AccelerometerSample(i.toFloat(), 0f, 0f, timeNs))
            timeNs += 50_000_000L
        }
        val xs = classifier.windows.single().filterIndexed { index, _ -> index % 3 == 0 }
        assertEquals((0 until 20).map { it.toFloat() }, xs)
    }

    @Test
    fun aggressiveStyleSpeedsUpRecording() = runTest {
        val classifier = FakeClassifier(DrivingStyle.AGGRESSIVE)
        val ai = service(classifier)
        ai.feed(60)
        assertTrue(ai.state.value.highRateRecording)

        classifier.style = DrivingStyle.CALM
        ai.feed(15)
        assertFalse(ai.state.value.highRateRecording)
    }

    @Test
    fun confidentAnomalyIsReportedOncePerCooldown() = runTest {
        val classifier = FakeClassifier(DrivingStyle.ANOMALY, confidence = 0.95f)
        val ai = service(classifier)
        val anomalies = mutableListOf<AiInsight>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ai.anomalies.collect { anomalies += it }
        }

        ai.feed(100) // 2 s: several anomaly predictions, but within the 3 s cooldown
        assertEquals(1, anomalies.size)
        ai.feed(150) // +3 s
        assertEquals(2, anomalies.size)
        assertEquals(2, ai.state.value.anomalyCount)
        collector.cancel()
    }

    @Test
    fun lowConfidenceAnomalyDoesNotTriggerActuator() = runTest {
        val classifier = FakeClassifier(DrivingStyle.ANOMALY, confidence = 0.5f)
        val ai = service(classifier)
        ai.feed(100)
        assertEquals(0, ai.state.value.anomalyCount)
    }

    @Test
    fun pauseClearsWindowButKeepsLastPrediction() = runTest {
        val classifier = FakeClassifier(DrivingStyle.AGGRESSIVE)
        val ai = service(classifier)
        ai.feed(60)
        ai.pause()
        assertEquals(AiStatus.PAUSED, ai.state.value.status)
        assertEquals(0, ai.state.value.windowFill)
        assertEquals(DrivingStyle.AGGRESSIVE, ai.state.value.insight?.style)
        assertFalse(ai.state.value.highRateRecording)

        val calls = classifier.windows.size
        ai.feed(30)
        assertEquals(calls, classifier.windows.size)
        assertEquals(AiStatus.COLLECTING, ai.state.value.status)
    }

    @Test
    fun anomalyConfidenceThresholdComesFromSettings() = runTest {
        settings.settings.value = DrivingSettings(anomalyConfidencePercent = 95)
        val classifier = FakeClassifier(DrivingStyle.ANOMALY, confidence = 0.9f)
        val ai = service(classifier)
        ai.feed(100)
        assertEquals(0, ai.state.value.anomalyCount)

        settings.settings.value = DrivingSettings(anomalyConfidencePercent = 85)
        ai.feed(15)
        assertEquals(1, ai.state.value.anomalyCount)
    }

    @Test
    fun cooldownComesFromSettings() = runTest {
        settings.settings.value = DrivingSettings(alertCooldownSeconds = 1)
        val ai = service(FakeClassifier(DrivingStyle.ANOMALY, confidence = 0.95f))
        ai.feed(150) // 3 s of data -> one anomaly per second after the window is full
        assertTrue(ai.state.value.anomalyCount >= 2)
    }

    @Test
    fun inferenceFailureStopsTheModelAndIsReported() = runTest {
        val classifier = FakeClassifier().apply { failure = IllegalStateException("model file is broken") }
        val ai = service(classifier)
        val messages = mutableListOf<Any>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { errors.messages.collect { messages += it } }
        ai.feed(60)
        assertEquals(AiStatus.ERROR, ai.state.value.status)
        assertEquals(1, messages.size)

        ai.feed(60) // no more attempts after an error
        ai.pause()
        assertEquals(AiStatus.ERROR, ai.state.value.status)
    }
}
