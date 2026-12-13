package com.example.drivingstyleanalyzer.ui.dashboard

import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetrySync
import com.example.drivingstyleanalyzer.services.ai.AiState
import com.example.drivingstyleanalyzer.services.monitoring.SensorStatus
import com.example.drivingstyleanalyzer.ui.main.AppTab

data class DashboardState(
    val ai: AiState = AiState(),
    val sync: TelemetrySync = TelemetrySync(),
    val ble: ConnectionState = ConnectionState.DISCONNECTED,
    val flashlightOn: Boolean = false,
    val paused: Boolean = false,
    val sensorStatus: SensorStatus = SensorStatus.WAITING,
    val recent: List<RecentRecord> = emptyList()
) {
    val bleLinked: Boolean
        get() = ble == ConnectionState.CONNECTED || ble == ConnectionState.DATA_TRANSFER
}

sealed interface DashboardAction {
    data object ToggleFlashlight : DashboardAction
    data object Vibrate : DashboardAction
    data object TogglePause : DashboardAction
    data object OpenHistory : DashboardAction
    data object OpenSettings : DashboardAction
}

sealed interface DashboardEvent {
    data class Navigate(val tab: AppTab) : DashboardEvent
}
