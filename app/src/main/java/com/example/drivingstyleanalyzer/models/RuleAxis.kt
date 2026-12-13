package com.example.drivingstyleanalyzer.models

import kotlin.math.abs
import kotlin.math.sqrt

/** What a smart rule compares with its threshold. */
enum class RuleAxis {
    X, Y, Z, MAGNITUDE;

    fun valueOf(acceleration: Acceleration): Float = when (this) {
        X -> abs(acceleration.x)
        Y -> abs(acceleration.y)
        Z -> abs(acceleration.z)
        MAGNITUDE -> with(acceleration) { sqrt(x * x + y * y + z * z) }
    }
}
