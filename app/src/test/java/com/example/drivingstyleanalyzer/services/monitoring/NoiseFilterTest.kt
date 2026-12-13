package com.example.drivingstyleanalyzer.services.monitoring

import com.example.drivingstyleanalyzer.models.Acceleration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoiseFilterTest {
    @Test
    fun firstSamplePassesThrough() {
        assertEquals(Acceleration(1f, 2f, 3f), NoiseFilter().filter(Acceleration(1f, 2f, 3f)))
    }

    @Test
    fun singleSpikeIsDamped() {
        val filter = NoiseFilter(0.3f)
        filter.filter(Acceleration())
        val spike = filter.filter(Acceleration(x = 10f))
        assertEquals(3f, spike.x, 1e-4f)
        assertTrue(filter.filter(Acceleration()).x < 3f)
    }

    @Test
    fun steadyValueIsReached() {
        val filter = NoiseFilter()
        filter.filter(Acceleration())
        var last = Acceleration()
        repeat(30) { last = filter.filter(Acceleration(y = -5f)) }
        assertEquals(-5f, last.y, 0.01f)
    }

    @Test
    fun resetForgetsHistory() {
        val filter = NoiseFilter()
        filter.filter(Acceleration(z = 9f))
        filter.reset()
        assertEquals(1f, filter.filter(Acceleration(z = 1f)).z)
    }

    @Test(expected = IllegalArgumentException::class)
    fun alphaMustBeValid() {
        NoiseFilter(0f)
    }
}
