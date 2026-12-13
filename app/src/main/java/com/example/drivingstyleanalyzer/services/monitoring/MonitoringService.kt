package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.di.ApplicationScope
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerationSource
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.models.TelemetryRecord
import com.example.drivingstyleanalyzer.models.TelemetryType
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.repositories.settings.SettingsProvider
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.example.drivingstyleanalyzer.services.ai.AiService
import com.example.drivingstyleanalyzer.services.ble.BleService
import com.example.drivingstyleanalyzer.services.common.Clock
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The whole chain of the smart system (lab 7):
 * sensor → noise filter → threshold analyzer + smart rules + AI → Room → Firebase,
 * and a critical state → vibration/torch + command to the BLE hub.
 */
@Singleton
class MonitoringService @Inject constructor(
    private val accelerometer: AccelerationSource,
    private val telemetry: TelemetryRepository,
    private val ble: BleService,
    private val actuators: ActuatorService,
    private val history: HistoryRepository,
    private val ai: AiService,
    private val settings: SettingsProvider,
    private val errors: ErrorReporter,
    private val clock: Clock,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val analyzer = DrivingAnalyzer()
    private val filter = NoiseFilter()
    private val rules = SmartRuleEngine()
    private var sensorJob: Job? = null
    private var anomalyJob: Job? = null
    private var lastHistorySampleNs: Long? = null
    private var screenVisible = false
    private val _state = MutableStateFlow(
        MonitoringState(sensorStatus = if (accelerometer.isAvailable) SensorStatus.WAITING else SensorStatus.MISSING)
    )
    val state = _state.asStateFlow()

    /** The app came to the foreground. */
    fun start() {
        screenVisible = true
        actuators.start()
        if (!_state.value.userPaused) startSensor()
    }

    /** The app went to the background. */
    fun stop() {
        screenVisible = false
        stopSensor()
        actuators.stop()
    }

    fun setUserPaused(paused: Boolean) {
        _state.update { it.copy(userPaused = paused) }
        if (paused) stopSensor() else if (screenVisible) startSensor()
    }

    fun resetCounts() {
        val analysis = analyzer.resetCounts()
        _state.update { it.copy(analysis = analysis) }
    }

    private fun startSensor() {
        if (sensorJob?.isActive == true || !accelerometer.isAvailable) return
        lastHistorySampleNs = null
        filter.reset()
        rules.reset()
        _state.update { it.copy(sensorStatus = SensorStatus.WAITING) }
        anomalyJob = scope.launch {
            ai.anomalies.collect { insight -> onCritical(CriticalEvent.Anomaly(insight.confidence), null) }
        }
        sensorJob = scope.launch {
            accelerometer.readings()
                .catch { error ->
                    errors.report(TAG, "Accelerometer stream failed", error)
                    _state.update { it.copy(sensorStatus = SensorStatus.ERROR) }
                }
                .collect(::processSample)
        }
    }

    private fun stopSensor() {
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

    private fun processSample(sample: AccelerometerSample) {
        val raw = Acceleration(sample.x, sample.y, sample.z)
        if (!raw.x.isFinite() || !raw.y.isFinite() || !raw.z.isFinite()) return
        val config = settings.settings.value
        val acceleration = filter.filter(raw)
        val previous = _state.value.analysis
        val analysis = analyzer.analyze(acceleration, sample.timestampNs, config.brakingThreshold, config.turnThreshold)
        _state.update { it.copy(acceleration = acceleration, analysis = analysis, sensorStatus = SensorStatus.ACTIVE) }
        // The model was trained on raw windows: short spikes are exactly what it looks for.
        ai.onSample(sample)

        val timestampMs = clock.nowMs()
        val event = actuators.onAnalysis(previous, analysis, timestampMs)
        val lastSample = lastHistorySampleNs
        val interval = if (ai.state.value.highRateRecording) FAST_HISTORY_INTERVAL_NS else HISTORY_INTERVAL_NS
        val sampleDue = lastSample == null || sample.timestampNs - lastSample >= interval
        if (sampleDue) lastHistorySampleNs = sample.timestampNs
        if (sampleDue || event != null) history.recordSample(HistorySample(timestampMs, acceleration), event)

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

        val cooldownNs = config.alertCooldownSeconds * NS_PER_SECOND
        rules.evaluate(acceleration, sample.timestampNs, config.rules, cooldownNs).forEach { rule ->
            onCritical(CriticalEvent.RuleFired(rule), acceleration)
        }
    }

    /** Critical state: actuator + Room (inside ActuatorService) + Firebase + BLE hub. */
    private fun onCritical(event: CriticalEvent, acceleration: Acceleration?) {
        val timestampMs = clock.nowMs()
        val values = acceleration ?: _state.value.acceleration
        val analysis = analyzer.countAnomaly()
        _state.update { it.copy(analysis = analysis) }
        when (event) {
            is CriticalEvent.Anomaly -> {
                actuators.onAnomaly(timestampMs)
                telemetry.save(TelemetryRecord(TelemetryType.ANOMALY, values, timestampMs), 0L)
                ble.send("ALERT:ANOMALY:${(event.confidence * 100).toInt()}")
            }
            is CriticalEvent.RuleFired -> {
                actuators.onRule(event.rule, timestampMs)
                telemetry.save(TelemetryRecord(TelemetryType.RULE, values, timestampMs), 0L)
                if (event.rule.action.sendsBle) ble.send("ALERT:RULE:${event.rule.axis.name}>${event.rule.threshold}")
            }
        }
    }

    private companion object {
        const val TAG = "MonitoringService"
        const val NS_PER_SECOND = 1_000_000_000L
        const val HISTORY_INTERVAL_NS = 1_000_000_000L
        const val FAST_HISTORY_INTERVAL_NS = 200_000_000L
    }
}
