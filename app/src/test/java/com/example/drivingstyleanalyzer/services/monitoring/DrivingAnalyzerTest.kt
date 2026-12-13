package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingAnalyzerTest {
    @Test
    fun stationaryDeviceProducesNoEvents() {
        val analyzer = DrivingAnalyzer()
        val result = analyzer.analyze(Acceleration(), 0L)
        assertEquals(0, result.brakingCount)
        assertEquals(0, result.turnCount)
        assertFalse(result.isBraking)
        assertFalse(result.isTurning)
    }

    @Test
    fun prolongedBrakingCountsOnce() {
        val analyzer = DrivingAnalyzer()
        repeat(200) { analyzer.analyze(Acceleration(y = -4f), it * 20_000_000L) }
        assertEquals(1, analyzer.analyze(Acceleration(y = -4f), 5_000_000_000L).brakingCount)
    }

    @Test
    fun fluctuationsAroundEntryThresholdDoNotRepeatTurn() {
        val analyzer = DrivingAnalyzer()
        analyzer.analyze(Acceleration(x = 3.2f), 0L)
        analyzer.analyze(Acceleration(x = 2.8f), 2_000_000_000L)
        val result = analyzer.analyze(Acceleration(x = 3.2f), 4_000_000_000L)
        assertEquals(1, result.turnCount)
        assertTrue(result.isTurning)
    }

    @Test
    fun newManeuverCountsAfterReleaseAndCooldown() {
        val analyzer = DrivingAnalyzer()
        analyzer.analyze(Acceleration(x = 4f), 0L)
        analyzer.analyze(Acceleration(), 100_000_000L)
        val result = analyzer.analyze(Acceleration(x = -4f), 2_000_000_000L)
        assertEquals(2, result.turnCount)
    }

    @Test
    fun quickRepeatedCrossingIsSuppressed() {
        val analyzer = DrivingAnalyzer()
        analyzer.analyze(Acceleration(y = -4f), 0L)
        analyzer.analyze(Acceleration(), 100_000_000L)
        val result = analyzer.analyze(Acceleration(y = -4f), 200_000_000L)
        assertEquals(1, result.brakingCount)
    }

    @Test
    fun simultaneousBrakingAndTurningCountIndependently() {
        val result = DrivingAnalyzer().analyze(Acceleration(x = -4f, y = -4f), 0L)
        assertEquals(1, result.brakingCount)
        assertEquals(1, result.turnCount)
        assertTrue(result.isBraking)
        assertTrue(result.isTurning)
    }

    @Test
    fun resetDuringHeldManeuverDoesNotCountItAgain() {
        val analyzer = DrivingAnalyzer()
        analyzer.analyze(Acceleration(y = -4f), 0L)
        analyzer.resetCounts()
        val result = analyzer.analyze(Acceleration(y = -4f), 3_000_000_000L)
        assertEquals(0, result.brakingCount)
        assertTrue(result.isBraking)
    }

    @Test
    fun pauseClearsActiveFlagsButRetainsCounts() {
        val analyzer = DrivingAnalyzer()
        analyzer.analyze(Acceleration(x = 4f, y = -4f), 0L)
        val result = analyzer.pause()
        assertEquals(1, result.brakingCount)
        assertEquals(1, result.turnCount)
        assertFalse(result.isBraking)
        assertFalse(result.isTurning)
    }

    @Test
    fun usesThresholdsFromSettings() {
        val analyzer = DrivingAnalyzer()
        assertEquals(0, analyzer.analyze(Acceleration(y = -4f), 0L, brakingThreshold = 5f).brakingCount)
        assertEquals(1, analyzer.analyze(Acceleration(y = -5f), 20_000_000L, brakingThreshold = 5f).brakingCount)
        // Release at 2/3 of the threshold: -3.5 is still braking for a threshold of 5.
        assertEquals(true, analyzer.analyze(Acceleration(y = -3.5f), 40_000_000L, brakingThreshold = 5f).isBraking)
        assertEquals(false, analyzer.analyze(Acceleration(y = -3f), 60_000_000L, brakingThreshold = 5f).isBraking)
        assertEquals(1, analyzer.analyze(Acceleration(x = 2f), 80_000_000L, turnThreshold = 1.5f).turnCount)
    }

    @Test
    fun anomaliesAreCountedAndReset() {
        val analyzer = DrivingAnalyzer()
        analyzer.countAnomaly()
        assertEquals(2, analyzer.countAnomaly().anomalyCount)
        assertEquals(0, analyzer.resetCounts().anomalyCount)
    }
}
