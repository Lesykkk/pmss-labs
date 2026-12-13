package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration
import kotlin.math.abs

object DrivingRules {
    /** An event ends when the value falls below this share of its threshold (hysteresis). */
    const val RELEASE_RATIO = 2f / 3f
    const val COOLDOWN_NS = 1_500_000_000L
}

/** Threshold analyzer: braking when Y ≤ −threshold, turn when |X| ≥ threshold. */
class DrivingAnalyzer {
    private var result = DrivingAnalysis()
    private var lastBrakingTime: Long? = null
    private var lastTurnTime: Long? = null

    fun analyze(
        acceleration: Acceleration,
        timestampNs: Long,
        brakingThreshold: Float = 3f,
        turnThreshold: Float = 3f
    ): DrivingAnalysis {
        val braking = if (result.isBraking) {
            acceleration.y < -brakingThreshold * DrivingRules.RELEASE_RATIO
        } else {
            acceleration.y <= -brakingThreshold
        }
        val turning = if (result.isTurning) {
            abs(acceleration.x) > turnThreshold * DrivingRules.RELEASE_RATIO
        } else {
            abs(acceleration.x) >= turnThreshold
        }

        val newBraking = braking && !result.isBraking && ready(lastBrakingTime, timestampNs)
        val newTurn = turning && !result.isTurning && ready(lastTurnTime, timestampNs)
        if (newBraking) lastBrakingTime = timestampNs
        if (newTurn) lastTurnTime = timestampNs

        result = result.copy(
            isBraking = braking,
            isTurning = turning,
            brakingCount = result.brakingCount + if (newBraking) 1 else 0,
            turnCount = result.turnCount + if (newTurn) 1 else 0
        )
        return result
    }

    fun countAnomaly(): DrivingAnalysis {
        result = result.copy(anomalyCount = result.anomalyCount + 1)
        return result
    }

    fun resetCounts(): DrivingAnalysis {
        result = result.copy(brakingCount = 0, turnCount = 0, anomalyCount = 0)
        lastBrakingTime = null
        lastTurnTime = null
        return result
    }

    fun pause(): DrivingAnalysis {
        result = result.copy(isBraking = false, isTurning = false)
        return result
    }

    private fun ready(previousTime: Long?, now: Long): Boolean =
        previousTime == null || now - previousTime >= DrivingRules.COOLDOWN_NS
}
