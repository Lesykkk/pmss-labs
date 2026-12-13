package com.example.drivingstyleanalyzer.integrations.actuators

import com.example.drivingstyleanalyzer.models.ActuatorResult

/** Physical (or simulated) outputs of the phone: torch and vibration motor. */
interface ActuatorDevice {
    fun toggleFlashlight(enabled: Boolean): ActuatorResult

    fun triggerAlarm(): ActuatorResult
}
