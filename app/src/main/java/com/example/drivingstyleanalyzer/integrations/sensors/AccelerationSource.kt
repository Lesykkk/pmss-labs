package com.example.drivingstyleanalyzer.integrations.sensors

import kotlinx.coroutines.flow.Flow

/** Stream of raw accelerometer samples (m/s², with gravity). */
interface AccelerationSource {
    val isAvailable: Boolean

    fun readings(): Flow<AccelerometerSample>
}
