package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration

/**
 * Exponential moving average: y = y + α (x − y).
 * Smooths sensor jitter so a single noisy sample cannot trigger an alert.
 */
class NoiseFilter(private val alpha: Float = DEFAULT_ALPHA) {
    init {
        require(alpha > 0f && alpha <= 1f) { "alpha must be in (0, 1]" }
    }

    private var last: Acceleration? = null

    fun filter(value: Acceleration): Acceleration {
        val previous = last
        val next = if (previous == null) {
            value
        } else {
            Acceleration(
                previous.x + alpha * (value.x - previous.x),
                previous.y + alpha * (value.y - previous.y),
                previous.z + alpha * (value.z - previous.z)
            )
        }
        last = next
        return next
    }

    fun reset() {
        last = null
    }

    companion object {
        const val DEFAULT_ALPHA = 0.3f
    }
}
