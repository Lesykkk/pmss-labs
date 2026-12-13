package com.example.drivingstyleanalyzer.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.monitoring.MonitoringService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val monitoring: MonitoringService,
    errors: ErrorReporter
) : ViewModel() {
    private val _state = MutableStateFlow(MainState())
    val state = _state.asStateFlow()
    private val _events = Channel<MainEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch { errors.messages.collect { _events.send(MainEvent.ShowMessage(it)) } }
    }

    fun onAction(action: MainAction) {
        when (action) {
            MainAction.Start -> monitoring.start()
            MainAction.Stop -> monitoring.stop()
            is MainAction.SelectTab -> _state.update { it.copy(tab = action.tab) }
        }
    }
}
