package com.example.drivingstyleanalyzer.services.actuators

import com.example.drivingstyleanalyzer.di.ApplicationScope
import com.example.drivingstyleanalyzer.integrations.actuators.ActuatorDevice
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.repositories.control.ControlRepository
import com.example.drivingstyleanalyzer.repositories.control.FlashlightCommand
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.services.common.Clock
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActuatorService @Inject constructor(
    private val actuator: ActuatorDevice,
    private val repository: ControlRepository,
    private val history: HistoryRepository,
    private val errors: ErrorReporter,
    private val clock: Clock,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val decisionEngine = DecisionEngine()
    private val _state = MutableStateFlow(ActuatorState())
    val state = _state.asStateFlow()
    private var commandJob: Job? = null

    fun start() {
        if (commandJob?.isActive == true) return
        _state.update { it.copy(controlStatus = ControlStatus.LISTENING) }
        commandJob = scope.launch {
            repository.commands
                .catch { error ->
                    // The app keeps working without remote control, so no popup.
                    errors.logOnly(TAG, "Could not read Firebase control", error)
                    _state.update { state -> state.copy(controlStatus = ControlStatus.ERROR) }
                }
                .collect { command ->
                    val status = when (command) {
                        FlashlightCommand.Missing -> ControlStatus.MISSING
                        FlashlightCommand.Invalid -> ControlStatus.INVALID
                        is FlashlightCommand.Set -> {
                            setFlashlight(command.enabled, FlashlightSource.FIREBASE)
                            ControlStatus.READY
                        }
                    }
                    _state.update { it.copy(controlStatus = status) }
                }
        }
    }

    fun stop() {
        commandJob?.cancel()
        commandJob = null
        if (_state.value.flashlightOn) {
            val result = actuator.toggleFlashlight(false)
            _state.update { it.copy(flashlightOn = result == ActuatorResult.FAILED, flashlightResult = result) }
        }
        _state.update { it.copy(controlStatus = ControlStatus.INACTIVE) }
    }

    fun setManualFlashlight(enabled: Boolean) = setFlashlight(enabled, FlashlightSource.MANUAL)

    fun testVibration() {
        val result = actuator.triggerAlarm()
        history.recordActuatorEvent(
            ActuatorEvent(clock.nowMs(), ActuatorAction.TEST_VIBRATION, ActuatorEventSource.MANUAL, result)
        )
        _state.update { it.copy(vibrationResult = result, manualVibration = true) }
    }

    /** Threshold analyzer found a new braking/turn: vibrate; the caller stores the event with its sample. */
    fun onAnalysis(previous: DrivingAnalysis, current: DrivingAnalysis, timestampMs: Long): ActuatorEvent? {
        val alert = decisionEngine.evaluate(previous, current) ?: return null
        val result = alarm(alert)
        val action = when (alert) {
            DrivingAlert.BRAKING -> ActuatorAction.BRAKING_ALERT
            DrivingAlert.TURN -> ActuatorAction.TURN_ALERT
            else -> ActuatorAction.COMBINED_ALERT
        }
        return ActuatorEvent(timestampMs, action, ActuatorEventSource.DRIVING, result)
    }

    /** The on-device model detected an anomaly. */
    fun onAnomaly(timestampMs: Long) {
        val result = alarm(DrivingAlert.ANOMALY)
        history.recordActuatorEvent(
            ActuatorEvent(timestampMs, ActuatorAction.ANOMALY_ALERT, ActuatorEventSource.DRIVING, result)
        )
    }

    /** A user smart rule fired: run its action and log it. */
    fun onRule(rule: SmartRule, timestampMs: Long) {
        val result = if (rule.action.vibrates) {
            alarm(DrivingAlert.RULE)
        } else {
            _state.update { it.copy(lastAlert = DrivingAlert.RULE, alertCount = it.alertCount + 1) }
            setFlashlight(true, FlashlightSource.RULE, record = false)
        }
        history.recordActuatorEvent(ActuatorEvent(timestampMs, ActuatorAction.RULE_ALERT, ActuatorEventSource.DRIVING, result))
    }

    private fun alarm(alert: DrivingAlert): ActuatorResult {
        val result = actuator.triggerAlarm()
        _state.update {
            it.copy(lastAlert = alert, alertCount = it.alertCount + 1, vibrationResult = result, manualVibration = false)
        }
        return result
    }

    private fun setFlashlight(enabled: Boolean, source: FlashlightSource, record: Boolean = true): ActuatorResult {
        val result = actuator.toggleFlashlight(enabled)
        if (record) {
            val action = if (enabled) ActuatorAction.FLASHLIGHT_ON else ActuatorAction.FLASHLIGHT_OFF
            val eventSource = if (source == FlashlightSource.FIREBASE) ActuatorEventSource.FIREBASE else ActuatorEventSource.MANUAL
            history.recordActuatorEvent(ActuatorEvent(clock.nowMs(), action, eventSource, result))
        }
        _state.update {
            it.copy(
                flashlightOn = if (result == ActuatorResult.FAILED) it.flashlightOn else enabled,
                flashlightSource = source,
                flashlightResult = result
            )
        }
        return result
    }

    private companion object {
        const val TAG = "ActuatorService"
    }
}
