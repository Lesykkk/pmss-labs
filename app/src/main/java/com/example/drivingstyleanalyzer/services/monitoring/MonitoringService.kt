package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerReader
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.models.TelemetryRecord
import com.example.drivingstyleanalyzer.models.TelemetryType
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.example.drivingstyleanalyzer.services.ai.AiService
import com.example.drivingstyleanalyzer.services.ble.BleService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SensorStatus { WAITING, ACTIVE, PAUSED, MISSING, ERROR }

data class MonitoringState(
    val acceleration: Acceleration = Acceleration(),
    val analysis: DrivingAnalysis = DrivingAnalysis(),
    val sensorStatus: SensorStatus = SensorStatus.WAITING
)

class MonitoringService(
    private val accelerometer: AccelerometerReader,
    private val telemetry: TelemetryRepository,
    private val ble: BleService,
    private val actuators: ActuatorService,
    private val history: HistoryRepository,
    private val ai: AiService,
    private val scope: CoroutineScope
) {
    private val analyzer = DrivingAnalyzer()
    private var sensorJob: Job? = null
    private var anomalyJob: Job? = null
    private var lastHistorySampleNs: Long? = null
    private val _state = MutableStateFlow(
        MonitoringState(sensorStatus = if (accelerometer.isAvailable) SensorStatus.WAITING else SensorStatus.MISSING)
    )
    val state = _state.asStateFlow()
    val sync = telemetry.sync

    fun start() {
        if (sensorJob?.isActive == true || !accelerometer.isAvailable) return
        lastHistorySampleNs = null
        _state.update { it.copy(sensorStatus = SensorStatus.WAITING) }
        anomalyJob = scope.launch {
            ai.anomalies.collect { actuators.onAnomaly(System.currentTimeMillis()) }
        }
        sensorJob = scope.launch {
            accelerometer.readings()
                .catch { _state.update { it.copy(sensorStatus = SensorStatus.ERROR) } }
                .collect(::processSample)
        }
    }

    fun stop() {
        sensorJob?.cancel()
        sensorJob = null
        anomalyJob?.cancel()
        anomalyJob = null
        ai.pause()
        val analysis = analyzer.pause()
        _state.update {
            it.copy(
                analysis = analysis,
                sensorStatus = when (it.sensorStatus) {
                    SensorStatus.MISSING, SensorStatus.ERROR -> it.sensorStatus
                    else -> SensorStatus.PAUSED
                }
            )
        }
    }

    fun resetCounts() {
        val analysis = analyzer.resetCounts()
        _state.update { it.copy(analysis = analysis) }
    }

    private fun processSample(sample: AccelerometerSample) {
        val acceleration = Acceleration(sample.x, sample.y, sample.z)
        val previous = _state.value.analysis
        val analysis = analyzer.analyze(acceleration, sample.timestampNs)
        _state.value = MonitoringState(acceleration, analysis, SensorStatus.ACTIVE)
        ai.onSample(sample)

        val timestampMs = System.currentTimeMillis()
        val event = actuators.onAnalysis(previous, analysis, timestampMs)
        val lastSample = lastHistorySampleNs
        // Lab 6: while the model sees aggressive driving or an anomaly, record history 5x more often.
        val interval = if (ai.state.value.highRateRecording) FAST_HISTORY_INTERVAL_NS else HISTORY_INTERVAL_NS
        val sampleDue = lastSample == null || sample.timestampNs - lastSample >= interval
        if (sampleDue) lastHistorySampleNs = sample.timestampNs
        if (sampleDue || event != null) {
            history.recordSample(HistorySample(timestampMs, acceleration), event)
        }

        val record = TelemetryRecord(TelemetryType.ACCELERATION, acceleration, timestampMs)
        telemetry.save(record, sample.timestampNs)
        if (analysis.brakingCount > previous.brakingCount) {
            telemetry.save(record.copy(type = TelemetryType.BRAKING), sample.timestampNs)
            ble.send("BRAKING:${analysis.brakingCount}")
        }
        if (analysis.turnCount > previous.turnCount) {
            telemetry.save(record.copy(type = TelemetryType.TURN), sample.timestampNs)
            ble.send("TURN:${analysis.turnCount}")
        }
    }

    private companion object {
        const val HISTORY_INTERVAL_NS = 1_000_000_000L
        const val FAST_HISTORY_INTERVAL_NS = 200_000_000L
    }
}
