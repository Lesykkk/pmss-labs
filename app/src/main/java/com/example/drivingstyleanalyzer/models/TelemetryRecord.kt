package com.example.drivingstyleanalyzer.models

data class TelemetryRecord(
    val type: TelemetryType,
    val acceleration: Acceleration,
    val timestampMs: Long
)
