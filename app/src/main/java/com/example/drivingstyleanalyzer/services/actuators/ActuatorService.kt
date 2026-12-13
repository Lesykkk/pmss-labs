package com.example.drivingstyleanalyzer.services.actuators

import android.util.Log
import com.example.drivingstyleanalyzer.integrations.actuators.SmartActuator
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.repositories.control.ControlRepository
import com.example.drivingstyleanalyzer.repositories.control.FlashlightCommand
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FlashlightSource { MANUAL, FIREBASE }
enum class ControlStatus { INACTIVE, LISTENING, MISSING, READY, INVALID, ERROR }

data class ActuatorState(
    val flashlightOn: Boolean = false,
    val flashlightSource: FlashlightSource? = null,
    val flashlightResult: ActuatorResult? = null,
    val controlStatus: ControlStatus = ControlStatus.INACTIVE,
    val lastAlert: DrivingAlert? = null,
    val alertCount: Int = 0,
    val vibrationResult: ActuatorResult? = null,
    val manualVibration: Boolean = false
)

class ActuatorService(
    private val actuator: SmartActuator,
    private val repository: ControlRepository,
    private val history: HistoryRepository,
    private val scope: CoroutineScope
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
                .catch {
                    Log.w("ActuatorService", "Could not read Firebase control", it)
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
            _state.update {
                it.copy(flashlightOn = result == ActuatorResult.FAILED, flashlightResult = result)
            }
        }
        _state.update { it.copy(controlStatus = ControlStatus.INACTIVE) }
    }

    fun setManualFlashlight(enabled: Boolean) = setFlashlight(enabled, FlashlightSource.MANUAL)

    fun testVibration() {
        val timestamp = System.currentTimeMillis()
        val result = actuator.triggerAlarm()
        history.recordActuatorEvent(
            ActuatorEvent(timestamp, ActuatorAction.TEST_VIBRATION, ActuatorEventSource.MANUAL, result)
        )
        _state.update { it.copy(vibrationResult = result, manualVibration = true) }
    }

    fun onAnalysis(previous: DrivingAnalysis, current: DrivingAnalysis, timestampMs: Long): ActuatorEvent? {
        val alert = decisionEngine.evaluate(previous, current) ?: return null
        val result = actuator.triggerAlarm()
        _state.update {
            it.copy(
                lastAlert = alert,
                alertCount = it.alertCount + 1,
                vibrationResult = result,
                manualVibration = false
            )
        }
        val action = when (alert) {
            DrivingAlert.BRAKING -> ActuatorAction.BRAKING_ALERT
            DrivingAlert.TURN -> ActuatorAction.TURN_ALERT
            DrivingAlert.BOTH -> ActuatorAction.COMBINED_ALERT
            DrivingAlert.ANOMALY -> ActuatorAction.ANOMALY_ALERT
        }
        return ActuatorEvent(timestampMs, action, ActuatorEventSource.DRIVING, result)
    }

    /** The on-device model detected an anomaly (lab 6): warn the driver and log it. */
    fun onAnomaly(timestampMs: Long) {
        val result = actuator.triggerAlarm()
        history.recordActuatorEvent(
            ActuatorEvent(timestampMs, ActuatorAction.ANOMALY_ALERT, ActuatorEventSource.DRIVING, result)
        )
        _state.update {
            it.copy(
                lastAlert = DrivingAlert.ANOMALY,
                alertCount = it.alertCount + 1,
                vibrationResult = result,
                manualVibration = false
            )
        }
    }

    private fun setFlashlight(enabled: Boolean, source: FlashlightSource) {
        val timestamp = System.currentTimeMillis()
        val result = actuator.toggleFlashlight(enabled)
        val action = if (enabled) ActuatorAction.FLASHLIGHT_ON else ActuatorAction.FLASHLIGHT_OFF
        val eventSource = when (source) {
            FlashlightSource.MANUAL -> ActuatorEventSource.MANUAL
            FlashlightSource.FIREBASE -> ActuatorEventSource.FIREBASE
        }
        history.recordActuatorEvent(ActuatorEvent(timestamp, action, eventSource, result))
        _state.update {
            it.copy(
                flashlightOn = if (result == ActuatorResult.FAILED) it.flashlightOn else enabled,
                flashlightSource = source,
                flashlightResult = result
            )
        }
    }
}
