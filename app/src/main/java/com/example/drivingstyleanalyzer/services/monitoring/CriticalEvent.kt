package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.SmartRule

/** A state that needs the driver's attention right now. */
sealed interface CriticalEvent {
    data class Anomaly(val confidence: Float) : CriticalEvent
    data class RuleFired(val rule: SmartRule) : CriticalEvent
}
