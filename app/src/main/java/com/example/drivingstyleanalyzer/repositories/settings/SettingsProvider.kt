package com.example.drivingstyleanalyzer.repositories.settings

import com.example.drivingstyleanalyzer.models.DrivingSettings
import kotlinx.coroutines.flow.StateFlow

/** Read side of the settings, used by the services that react to them. */
interface SettingsProvider {
    val settings: StateFlow<DrivingSettings>
}
