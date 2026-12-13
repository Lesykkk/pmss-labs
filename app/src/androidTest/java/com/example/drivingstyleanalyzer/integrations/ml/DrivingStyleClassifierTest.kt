package com.example.drivingstyleanalyzer.integrations.ml

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.drivingstyleanalyzer.models.DrivingStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.PI
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class DrivingStyleClassifierTest {
    private val classifier = DrivingStyleClassifier(InstrumentationRegistry.getInstrumentation().targetContext)

    @After
    fun close() = classifier.close()

    /** Phone held upright in portrait (emulator default) plus a deterministic small noise. */
    private fun window(extra: (Int) -> Triple<Float, Float, Float> = { Triple(0f, 0f, 0f) }): FloatArray {
        val values = FloatArray(DrivingStyleClassifier.WINDOW_SIZE * DrivingStyleClassifier.AXES)
        for (i in 0 until DrivingStyleClassifier.WINDOW_SIZE) {
            val noise = 0.05f * sin(i * 1.7f)
            val (dx, dy, dz) = extra(i)
            values[i * 3] = noise + dx
            values[i * 3 + 1] = 9.77f + dy
            values[i * 3 + 2] = 0.81f - noise + dz
        }
        return values
    }

    @Test
    fun probabilitiesSumToOne() {
        val insight = classifier.classify(window())
        assertEquals(DrivingStyle.entries.size, insight.probabilities.size)
        assertEquals(1f, insight.probabilities.sum(), 0.01f)
    }

    @Test
    fun steadyPhoneIsCalm() {
        assertEquals(DrivingStyle.CALM, classifier.classify(window()).style)
    }

    @Test
    fun steadyPhoneInAnotherOrientationIsCalm() {
        val flat = FloatArray(60) { if (it % 3 == 2) 9.81f else 0f }
        assertEquals(DrivingStyle.CALM, classifier.classify(flat).style)
    }

    @Test
    fun slalomIsAggressive() {
        val insight = classifier.classify(window { i -> Triple(4.5f * sin(2 * PI * i / 12).toFloat(), 0f, 0f) })
        assertEquals(DrivingStyle.AGGRESSIVE, insight.style)
    }

    @Test
    fun hardBrakingIsAggressive() {
        val insight = classifier.classify(window { i ->
            val braking = if (i in 5..16) -5f * sin(PI * (i - 5) / 11).toFloat() else 0f
            Triple(0f, braking, 0f)
        })
        assertEquals(DrivingStyle.AGGRESSIVE, insight.style)
    }

    @Test
    fun shortStrongSpikeIsAnomaly() {
        val insight = classifier.classify(window { i -> Triple(0f, 0f, if (i == 10) 18f else 0f) })
        assertEquals(DrivingStyle.ANOMALY, insight.style)
        assertTrue(insight.confidence > 0.6f)
    }
}
