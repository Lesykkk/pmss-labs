package com.example.drivingstyleanalyzer.services.actuators

import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis

enum class DrivingAlert { BRAKING, TURN, BOTH, ANOMALY }

class DecisionEngine {
    fun evaluate(previous: DrivingAnalysis, current: DrivingAnalysis): DrivingAlert? {
        val braking = current.brakingCount > previous.brakingCount
        val turning = current.turnCount > previous.turnCount
        return when {
            braking && turning -> DrivingAlert.BOTH
            braking -> DrivingAlert.BRAKING
            turning -> DrivingAlert.TURN
            else -> null
        }
    }
}
