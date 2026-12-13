package com.example.drivingstyleanalyzer.ui.analytics

import com.example.drivingstyleanalyzer.models.Acceleration

enum class AccelerationAxis {
    X, Y, Z;

    fun valueOf(acceleration: Acceleration): Float = when (this) {
        X -> acceleration.x
        Y -> acceleration.y
        Z -> acceleration.z
    }
}
