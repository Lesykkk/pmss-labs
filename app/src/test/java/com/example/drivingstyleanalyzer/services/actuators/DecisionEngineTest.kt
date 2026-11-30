package com.example.drivingstyleanalyzer.services.actuators

import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DecisionEngineTest {
    private val engine = DecisionEngine()

    @Test
    fun detectsEachNewEventAndCombinesSimultaneousEvents() {
        val before = DrivingAnalysis()
        assertEquals(DrivingAlert.BRAKING, engine.evaluate(before, before.copy(brakingCount = 1)))
        assertEquals(DrivingAlert.TURN, engine.evaluate(before, before.copy(turnCount = 1)))
        assertEquals(DrivingAlert.BOTH, engine.evaluate(before, before.copy(brakingCount = 1, turnCount = 1)))
    }

    @Test
    fun sustainedEventAndResetDoNotTriggerAnotherAlert() {
        val active = DrivingAnalysis(isBraking = true, brakingCount = 1)
        assertNull(engine.evaluate(active, active))
        assertNull(engine.evaluate(active, active.copy(brakingCount = 0)))
    }
}
