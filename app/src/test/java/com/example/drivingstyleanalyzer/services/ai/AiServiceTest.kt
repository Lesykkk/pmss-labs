package com.example.drivingstyleanalyzer.services.ai

import com.example.drivingstyleanalyzer.integrations.ml.StyleClassifier
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle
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
    private class FakeClassifier(var style: DrivingStyle = DrivingStyle.CALM, var confidence: Float = 0.9f) :
        StyleClassifier {
        val windows = mutableListOf<FloatArray>()
        override fun classify(window: FloatArray): AiInsight {
            windows += window
            val probabilities = DrivingStyle.entries.map { if (it == style) confidence else (1f - confidence) / 2f }
            return AiInsight(style, confidence, probabilities)
        }
    }

    private var timeNs = 0L

    private fun TestScope.service(classifier: FakeClassifier): AiService {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return AiService({ classifier }, TestScope(dispatcher), dispatcher)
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
}
