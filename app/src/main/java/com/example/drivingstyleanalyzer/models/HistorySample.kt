package com.example.drivingstyleanalyzer.models

data class HistorySample(
    val timestampMs: Long,
    val acceleration: Acceleration
)
