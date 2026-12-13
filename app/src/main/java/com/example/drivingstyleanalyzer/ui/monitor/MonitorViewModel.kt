package com.example.drivingstyleanalyzer.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.repositories.settings.SettingsProvider
import com.example.drivingstyleanalyzer.repositories.telemetry.SyncStatus
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.ble.BleService
import com.example.drivingstyleanalyzer.services.monitoring.MonitoringService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MonitorViewModel @Inject constructor(
    private val monitoring: MonitoringService,
    private val ble: BleService,
    telemetry: TelemetryRepository,
    settings: SettingsProvider
) : ViewModel() {
    private val _state = MutableStateFlow(MonitorState())
    val state = _state.asStateFlow()
    private val _events = Channel<MonitorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            monitoring.state.collect { value ->
                _state.update {
                    it.copy(acceleration = value.acceleration, analysis = value.analysis, sensorStatus = value.sensorStatus)
                }
            }
        }
        viewModelScope.launch { ble.state.collect { value -> _state.update { it.copy(ble = value) } } }
        viewModelScope.launch { telemetry.sync.collect { value -> _state.update { it.copy(sync = value) } } }
        viewModelScope.launch {
            settings.settings.collect { value ->
                _state.update { it.copy(brakingThreshold = value.brakingThreshold, turnThreshold = value.turnThreshold) }
            }
        }
        viewModelScope.launch {
            telemetry.sync.map { it.status == SyncStatus.PENDING }.distinctUntilChanged().collectLatest { pending ->
                if (pending) {
                    delay(OFFLINE_NOTICE_DELAY_MS)
                    _events.send(MonitorEvent.CloudOffline)
                }
            }
        }
    }

    fun onAction(action: MonitorAction) {
        when (action) {
            MonitorAction.ResetClick -> {
                monitoring.resetCounts()
                _events.trySend(MonitorEvent.CountersReset)
            }
            MonitorAction.ScanClick -> ble.scan()
            is MonitorAction.ConnectClick -> ble.connect(action.device)
            MonitorAction.DisconnectClick -> ble.disconnect()
        }
    }

    private companion object {
        const val OFFLINE_NOTICE_DELAY_MS = 2_000L
    }
}
