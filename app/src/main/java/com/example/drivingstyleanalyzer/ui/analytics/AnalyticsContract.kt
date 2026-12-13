package com.example.drivingstyleanalyzer.ui.analytics

import com.example.drivingstyleanalyzer.models.HistoryEvent
import com.example.drivingstyleanalyzer.models.HistorySample

sealed interface HistoryContent {
    data object Loading : HistoryContent
    data object Error : HistoryContent
    data class Ready(val samples: List<HistorySample>, val events: List<HistoryEvent>) : HistoryContent
}

data class AnalyticsState(
    val content: HistoryContent = HistoryContent.Loading,
    val axis: AccelerationAxis = AccelerationAxis.Y,
    val writeFailed: Boolean = false
)

sealed interface AnalyticsAction {
    data object Retry : AnalyticsAction
    data class SelectAxis(val axis: AccelerationAxis) : AnalyticsAction
}
