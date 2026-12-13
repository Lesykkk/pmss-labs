package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration

data class MonitoringState(
    /** After the noise filter; this is what the analyzer and the rules see. */
    val acceleration: Acceleration = Acceleration(),
    val analysis: DrivingAnalysis = DrivingAnalysis(),
    val sensorStatus: SensorStatus = SensorStatus.WAITING,
    /** The user pressed "Pause" on the dashboard. */
    val userPaused: Boolean = false
)
