package com.example.drivingstyleanalyzer.ui.common

import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.models.HistoryEvent
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.services.ai.AiState
import com.example.drivingstyleanalyzer.services.ai.AiStatus
import com.example.drivingstyleanalyzer.services.ble.LogEntry

/** Fake data for @Preview functions only. */
object PreviewSamples {
    private const val NOW = 1_765_650_000_000L

    fun ai(style: DrivingStyle = DrivingStyle.CALM): AiState {
        val probabilities = when (style) {
            DrivingStyle.CALM -> listOf(0.94f, 0.05f, 0.01f)
            DrivingStyle.AGGRESSIVE -> listOf(0.12f, 0.83f, 0.05f)
            DrivingStyle.ANOMALY -> listOf(0.03f, 0.06f, 0.91f)
        }
        return AiState(
            status = AiStatus.ACTIVE,
            insight = AiInsight(style, probabilities[style.ordinal], probabilities, inferenceUs = 310),
            windowFill = 20,
            inferenceCount = 128,
            anomalyCount = if (style == DrivingStyle.ANOMALY) 1 else 0
        )
    }

    val event = ActuatorEvent(NOW, ActuatorAction.ANOMALY_ALERT, ActuatorEventSource.DRIVING, ActuatorResult.APPLIED)

    val events = listOf(
        HistoryEvent(3, event),
        HistoryEvent(2, ActuatorEvent(NOW - 40_000, ActuatorAction.BRAKING_ALERT, ActuatorEventSource.DRIVING, ActuatorResult.APPLIED)),
        HistoryEvent(1, ActuatorEvent(NOW - 90_000, ActuatorAction.FLASHLIGHT_ON, ActuatorEventSource.FIREBASE, ActuatorResult.SIMULATED))
    )

    val samples = List(30) { index ->
        val t = index / 4f
        HistorySample(NOW - (30 - index) * 1_000L, Acceleration(kotlin.math.sin(t) * 2f, 9.7f - kotlin.math.cos(t) * 3f, 0.8f))
    }

    val recent = listOf(
        RecentRecord.Event(3, event),
        RecentRecord.Sample(NOW - 1_000, Acceleration(0.3f, 9.6f, 0.9f)),
        RecentRecord.Event(2, events[1].event),
        RecentRecord.Sample(NOW - 41_000, Acceleration(-0.1f, 6.2f, 0.7f)),
        RecentRecord.Sample(NOW - 42_000, Acceleration(0.2f, 9.8f, 0.8f))
    )

    val log = listOf(
        LogEntry(NOW - 5_000, "Connected to DriveHub-Mock"),
        LogEntry(NOW - 2_000, "TX -> ALERT:ANOMALY:91"),
        LogEntry(NOW - 1_700, "ACK <- OK")
    )
}
