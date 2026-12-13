package com.example.drivingstyleanalyzer.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val history: HistoryRepository,
    private val errors: ErrorReporter
) : ViewModel() {
    private val _state = MutableStateFlow(AnalyticsState())
    val state = _state.asStateFlow()
    private val readAttempt = MutableStateFlow(0)

    init {
        viewModelScope.launch { observeHistory() }
        viewModelScope.launch { history.writeFailed.collect { value -> _state.update { it.copy(writeFailed = value) } } }
    }

    fun onAction(action: AnalyticsAction) {
        when (action) {
            AnalyticsAction.Retry -> readAttempt.update { it + 1 }
            is AnalyticsAction.SelectAxis -> _state.update { it.copy(axis = action.axis) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeHistory() {
        readAttempt.collectLatest {
            combine(history.observeSamples(CHART_SAMPLE_LIMIT), history.observeEvents(EVENT_LIMIT)) { samples, events ->
                HistoryContent.Ready(samples, events) as HistoryContent
            }
                .onStart { emit(HistoryContent.Loading) }
                .catch { error ->
                    errors.logOnly(TAG, "Could not read driving history", error)
                    emit(HistoryContent.Error)
                }
                .collect { content -> _state.update { it.copy(content = content) } }
        }
    }

    private companion object {
        const val TAG = "AnalyticsViewModel"
        const val CHART_SAMPLE_LIMIT = 60
        const val EVENT_LIMIT = 100
    }
}
