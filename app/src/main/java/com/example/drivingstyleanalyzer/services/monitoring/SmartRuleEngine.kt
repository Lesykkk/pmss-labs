package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.SmartRule

/**
 * Runs the user's "if |axis| > N then action" rules on filtered samples.
 * Against false triggers a rule fires only after [CONFIRM_SAMPLES] samples in a row above
 * its threshold, re-arms only after the value drops below 80 % of it, and then waits the cooldown.
 */
class SmartRuleEngine {
    private class RuleState(var above: Int = 0, var armed: Boolean = true, var lastFiredNs: Long? = null)

    private val states = mutableMapOf<Long, RuleState>()

    fun evaluate(
        acceleration: Acceleration,
        timestampNs: Long,
        rules: List<SmartRule>,
        cooldownNs: Long
    ): List<SmartRule> {
        states.keys.retainAll(rules.map { it.id }.toSet())
        return rules.filter { rule ->
            val state = states.getOrPut(rule.id) { RuleState() }
            if (!rule.enabled) {
                state.above = 0
                state.armed = true
                return@filter false
            }
            val value = rule.axis.valueOf(acceleration)
            if (value > rule.threshold) {
                state.above++
            } else {
                state.above = 0
                if (value < rule.threshold * REARM_RATIO) state.armed = true
            }
            val last = state.lastFiredNs
            val fire = state.armed && state.above >= CONFIRM_SAMPLES &&
                (last == null || timestampNs - last >= cooldownNs)
            if (fire) {
                state.armed = false
                state.lastFiredNs = timestampNs
            }
            fire
        }
    }

    fun reset() = states.clear()

    companion object {
        const val CONFIRM_SAMPLES = 3
        const val REARM_RATIO = 0.8f
    }
}
