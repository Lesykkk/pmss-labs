package com.example.drivingstyleanalyzer.models

data class ActuatorEvent(
    val timestampMs: Long,
    val action: ActuatorAction,
    val source: ActuatorEventSource,
    val result: ActuatorResult
)
