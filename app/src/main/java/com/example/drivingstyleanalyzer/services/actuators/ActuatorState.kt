package com.example.drivingstyleanalyzer.services.actuators

import com.example.drivingstyleanalyzer.models.ActuatorResult

data class ActuatorState(
    val flashlightOn: Boolean = false,
    val flashlightSource: FlashlightSource? = null,
    val flashlightResult: ActuatorResult? = null,
    val controlStatus: ControlStatus = ControlStatus.INACTIVE,
    val lastAlert: DrivingAlert? = null,
    val alertCount: Int = 0,
    val vibrationResult: ActuatorResult? = null,
    val manualVibration: Boolean = false
)
