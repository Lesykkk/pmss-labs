package com.example.drivingstyleanalyzer.services.ai

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorWindowTest {
    @Test
    fun fillsUpToCapacity() {
        val window = SensorWindow(3)
        window.add(1f, 2f, 3f)
        assertEquals(1, window.size)
        assertFalse(window.isFull)
        window.add(4f, 5f, 6f)
        window.add(7f, 8f, 9f)
        assertTrue(window.isFull)
        assertArrayEquals(floatArrayOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 9f), window.toInput(), 0f)
    }

    @Test
    fun overwritesOldestAndKeepsTimeOrder() {
        val window = SensorWindow(3)
        repeat(5) { i -> window.add(i.toFloat(), i * 10f, i * 100f) }
        assertEquals(3, window.size)
        assertArrayEquals(
            floatArrayOf(2f, 20f, 200f, 3f, 30f, 300f, 4f, 40f, 400f),
            window.toInput(),
            0f
        )
    }

    @Test
    fun clearStartsAgain() {
        val window = SensorWindow(2)
        window.add(1f, 1f, 1f)
        window.add(2f, 2f, 2f)
        window.clear()
        assertEquals(0, window.size)
        window.add(3f, 3f, 3f)
        assertArrayEquals(floatArrayOf(3f, 3f, 3f), window.toInput(), 0f)
    }
}
