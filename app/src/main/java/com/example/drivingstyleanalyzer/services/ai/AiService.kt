package com.example.drivingstyleanalyzer.services.ai

import android.util.Log
import com.example.drivingstyleanalyzer.integrations.ml.DrivingStyleClassifier
import com.example.drivingstyleanalyzer.integrations.ml.StyleClassifier
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AiStatus { IDLE, COLLECTING, ACTIVE, PAUSED, ERROR }

data class AiState(
    val status: AiStatus = AiStatus.IDLE,
    val insight: AiInsight? = null,
    val windowFill: Int = 0,
    val inferenceCount: Int = 0,
    val anomalyCount: Int = 0
) {
    /** Aggressive driving or an anomaly: history is written more often (lab 5). */
    val highRateRecording: Boolean
        get() = status == AiStatus.ACTIVE && insight != null && insight.style != DrivingStyle.CALM
}

/**
 * Collects accelerometer samples into a 1 s window (20 Hz) and runs the TFLite model
 * on [Dispatchers.Default] every [STRIDE] new samples, so the UI thread is never blocked.
 */
class AiService(
    private val classifierProvider: () -> StyleClassifier,
    private val scope: CoroutineScope,
    private val inferenceDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val window = SensorWindow(DrivingStyleClassifier.WINDOW_SIZE)
    private var classifier: StyleClassifier? = null
    private var nextSampleNs: Long? = null
    private var newSamples = 0
    private var inferenceJob: Job? = null
    private var lastAnomalyNs: Long? = null

    private val _state = MutableStateFlow(AiState())
    val state = _state.asStateFlow()

    private val _anomalies = MutableSharedFlow<AiInsight>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** A new anomaly detected with enough confidence; the actuator reacts to it (lab 4). */
    val anomalies = _anomalies.asSharedFlow()

    fun onSample(sample: AccelerometerSample) {
        if (_state.value.status == AiStatus.ERROR || !accept(sample.timestampNs)) return

        window.add(sample.x, sample.y, sample.z)
        newSamples++
        if (!window.isFull) {
            _state.update { it.copy(status = AiStatus.COLLECTING, windowFill = window.size) }
            return
        }
        if (newSamples < STRIDE || inferenceJob?.isActive == true) return

        newSamples = 0
        val input = window.toInput()
        val windowEndNs = sample.timestampNs
        inferenceJob = scope.launch {
            try {
                val insight = withContext(inferenceDispatcher) {
                    val model = classifier ?: classifierProvider().also { classifier = it }
                    model.classify(input)
                }
                publish(insight, windowEndNs)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "On-device inference failed", error)
                _state.update { it.copy(status = AiStatus.ERROR) }
            }
        }
    }

    fun pause() {
        inferenceJob?.cancel()
        inferenceJob = null
        window.clear()
        nextSampleNs = null
        newSamples = 0
        _state.update {
            if (it.status == AiStatus.ERROR) it else it.copy(status = AiStatus.PAUSED, windowFill = 0)
        }
    }

    /** Downsamples the sensor stream (~50 Hz) to the model rate of 20 Hz. */
    private fun accept(timestampNs: Long): Boolean {
        val next = nextSampleNs
        if (next != null && timestampNs < next) return false
        nextSampleNs = if (next == null || timestampNs - next >= SAMPLE_PERIOD_NS) {
            timestampNs + SAMPLE_PERIOD_NS
        } else {
            next + SAMPLE_PERIOD_NS
        }
        return true
    }

    private fun publish(insight: AiInsight, timestampNs: Long) {
        val lastAnomaly = lastAnomalyNs
        val newAnomaly = insight.style == DrivingStyle.ANOMALY &&
            insight.confidence >= ANOMALY_CONFIDENCE &&
            (lastAnomaly == null || timestampNs - lastAnomaly >= ANOMALY_COOLDOWN_NS)
        if (newAnomaly) lastAnomalyNs = timestampNs

        _state.update {
            it.copy(
                status = AiStatus.ACTIVE,
                insight = insight,
                windowFill = window.size,
                inferenceCount = it.inferenceCount + 1,
                anomalyCount = it.anomalyCount + if (newAnomaly) 1 else 0
            )
        }
        if (newAnomaly) _anomalies.tryEmit(insight)
    }

    companion object {
        private const val TAG = "AiService"
        const val SAMPLE_PERIOD_NS = 50_000_000L
        /** Run the model every 5 new samples (4 times per second). */
        const val STRIDE = 5
        const val ANOMALY_CONFIDENCE = 0.6f
        const val ANOMALY_COOLDOWN_NS = 3_000_000_000L
    }
}
