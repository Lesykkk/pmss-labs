package com.example.drivingstyleanalyzer.services.ai

import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle

data class AiState(
    val status: AiStatus = AiStatus.IDLE,
    val insight: AiInsight? = null,
    val windowFill: Int = 0,
    val inferenceCount: Int = 0,
    val anomalyCount: Int = 0
) {
    /** Aggressive driving or an anomaly: history is written more often. */
    val highRateRecording: Boolean
        get() = status == AiStatus.ACTIVE && insight != null && insight.style != DrivingStyle.CALM
}
