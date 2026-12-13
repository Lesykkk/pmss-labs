package com.example.drivingstyleanalyzer.models

data class HistorySample(
    val timestampMs: Long,
    val acceleration: Acceleration
)

enum class ActuatorAction { BRAKING_ALERT, TURN_ALERT, COMBINED_ALERT, ANOMALY_ALERT, TEST_VIBRATION, FLASHLIGHT_ON, FLASHLIGHT_OFF }

enum class ActuatorEventSource { DRIVING, MANUAL, FIREBASE }

enum class ActuatorResult { APPLIED, SIMULATED, FAILED }

data class ActuatorEvent(
    val timestampMs: Long,
    val action: ActuatorAction,
    val source: ActuatorEventSource,
    val result: ActuatorResult
)

data class HistoryEvent(val id: Long, val event: ActuatorEvent)
