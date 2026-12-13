package com.example.drivingstyleanalyzer.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.example.drivingstyleanalyzer.services.ai.AiService
import com.example.drivingstyleanalyzer.services.ble.BleService
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.monitoring.MonitoringService
import com.example.drivingstyleanalyzer.ui.main.AppTab
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val monitoring: MonitoringService,
    private val actuators: ActuatorService,
    ai: AiService,
    ble: BleService,
    telemetry: TelemetryRepository,
    history: HistoryRepository,
    errors: ErrorReporter
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    val state = _state.asStateFlow()
    private val _events = Channel<DashboardEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch { ai.state.collect { value -> _state.update { it.copy(ai = value) } } }
        viewModelScope.launch { telemetry.sync.collect { value -> _state.update { it.copy(sync = value) } } }
        viewModelScope.launch { ble.state.collect { value -> _state.update { it.copy(ble = value.connection) } } }
        viewModelScope.launch {
            actuators.state.collect { value -> _state.update { it.copy(flashlightOn = value.flashlightOn) } }
        }
        viewModelScope.launch {
            monitoring.state.collect { value ->
                _state.update { it.copy(paused = value.userPaused, sensorStatus = value.sensorStatus) }
            }
        }
        viewModelScope.launch {
            history.observeRecent(RECENT_LIMIT)
                .catch { error -> errors.report(TAG, "Could not read recent records", error) }
                .collect { value -> _state.update { it.copy(recent = value) } }
        }
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.ToggleFlashlight -> actuators.setManualFlashlight(!_state.value.flashlightOn)
            DashboardAction.Vibrate -> actuators.testVibration()
            DashboardAction.TogglePause -> monitoring.setUserPaused(!_state.value.paused)
            DashboardAction.OpenHistory -> _events.trySend(DashboardEvent.Navigate(AppTab.ANALYTICS))
            DashboardAction.OpenSettings -> _events.trySend(DashboardEvent.Navigate(AppTab.SETTINGS))
        }
    }

    private companion object {
        const val TAG = "DashboardViewModel"
        const val RECENT_LIMIT = 5
    }
}
