package com.example.drivingstyleanalyzer.ui.analytics

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.DrivingApp
import com.example.drivingstyleanalyzer.models.HistoryEvent
import com.example.drivingstyleanalyzer.models.HistorySample
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface AnalyticsState {
    data object Loading : AnalyticsState
    data object Error : AnalyticsState
    data class Ready(val samples: List<HistorySample>, val events: List<HistoryEvent>) : AnalyticsState
}

class SensorViewModel(app: Application) : AndroidViewModel(app) {
    private val history = (app as DrivingApp).history
    private val readAttempt = MutableStateFlow(0)
    val writeFailed = history.writeFailed

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = readAttempt.flatMapLatest {
        combine<List<HistorySample>, List<HistoryEvent>, AnalyticsState>(
            history.observeSamples(CHART_SAMPLE_LIMIT),
            history.observeEvents(EVENT_LIMIT)
        ) { samples, events -> AnalyticsState.Ready(samples, events) }
            .onStart { emit(AnalyticsState.Loading) }
            .catch { error ->
                Log.e(TAG, "Could not read driving history", error)
                emit(AnalyticsState.Error)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsState.Loading)

    fun retry() {
        readAttempt.update { it + 1 }
    }

    private companion object {
        const val TAG = "SensorViewModel"
        const val CHART_SAMPLE_LIMIT = 50
        const val EVENT_LIMIT = 100
    }
}
