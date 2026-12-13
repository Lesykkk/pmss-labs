package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartRuleEngineTest {
    private val engine = SmartRuleEngine()
    private val rule = SmartRule(id = 1, axis = RuleAxis.X, threshold = 10f)
    private var time = 0L

    private fun step(x: Float, rules: List<SmartRule> = listOf(rule), cooldownNs: Long = 3_000_000_000L): List<SmartRule> {
        time += 20_000_000L
        return engine.evaluate(Acceleration(x = x), time, rules, cooldownNs)
    }

    @Test
    fun firesAfterThreeSamplesInARow() {
        assertTrue(step(11f).isEmpty())
        assertTrue(step(11f).isEmpty())
        assertEquals(listOf(rule), step(11f))
    }

    @Test
    fun singleNoisySampleDoesNotFire() {
        repeat(20) {
            step(12f)
            step(1f)
        }
        assertTrue(step(1f).isEmpty())
        assertEquals(0, (1..20).count { step(if (it % 2 == 0) 12f else 0f).isNotEmpty() })
    }

    @Test
    fun negativeValuesCountByAbsoluteValue() {
        step(-11f)
        step(-11f)
        assertEquals(listOf(rule), step(-11f))
    }

    @Test
    fun staysQuietWhileValueStaysHighAndReArmsBelowEightyPercent() {
        repeat(3) { step(11f) }
        repeat(200) { assertTrue(step(11f).isEmpty()) } // 4 s above the threshold: one alarm only
        step(9f) // 90 %: not re-armed yet
        repeat(2) { step(11f) }
        assertTrue(step(11f).isEmpty())
        step(7f) // below 80 %: re-armed
        repeat(2) { step(11f) }
        assertEquals(listOf(rule), step(11f))
    }

    @Test
    fun cooldownBlocksFastRepeats() {
        repeat(3) { step(11f, cooldownNs = 10_000_000_000L) }
        step(0f, cooldownNs = 10_000_000_000L)
        repeat(2) { step(11f, cooldownNs = 10_000_000_000L) }
        assertTrue(step(11f, cooldownNs = 10_000_000_000L).isEmpty())
    }

    @Test
    fun disabledRuleNeverFires() {
        val disabled = rule.copy(enabled = false)
        repeat(10) { assertTrue(step(20f, listOf(disabled)).isEmpty()) }
    }

    @Test
    fun magnitudeRuleUsesVectorLength() {
        val magnitude = SmartRule(2, RuleAxis.MAGNITUDE, 12f)
        val fired = (1..3).map {
            time += 20_000_000L
            engine.evaluate(Acceleration(8f, 8f, 8f), time, listOf(magnitude), 0L)
        }
        assertEquals(listOf(magnitude), fired.last())
        engine.reset()
        time += 20_000_000L
        assertTrue(engine.evaluate(Acceleration(8f, 8f, 8f), time, listOf(magnitude), 0L).isEmpty())
    }

    @Test
    fun removedRulesAreForgotten() {
        repeat(2) { step(11f) }
        step(0f, rules = emptyList())
        assertTrue(step(11f).isEmpty())
    }

    @Test
    fun ruleAxisValues() {
        val a = Acceleration(-3f, 4f, -12f)
        assertEquals(3f, RuleAxis.X.valueOf(a))
        assertEquals(4f, RuleAxis.Y.valueOf(a))
        assertEquals(12f, RuleAxis.Z.valueOf(a))
        assertEquals(13f, RuleAxis.MAGNITUDE.valueOf(a), 1e-4f)
    }
}
