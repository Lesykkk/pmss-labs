package com.example.drivingstyleanalyzer.services.ai

/**
 * Circular buffer with the last [capacity] accelerometer samples (x, y, z).
 * New samples overwrite the oldest ones; [toInput] returns them oldest first,
 * flattened row by row — exactly the [1, capacity, 3] layout the model expects.
 */
class SensorWindow(val capacity: Int) {
    private val values = FloatArray(capacity * AXES)
    private var next = 0
    var size = 0
        private set

    val isFull: Boolean get() = size == capacity

    fun add(x: Float, y: Float, z: Float) {
        val offset = next * AXES
        values[offset] = x
        values[offset + 1] = y
        values[offset + 2] = z
        next = (next + 1) % capacity
        if (size < capacity) size++
    }

    fun toInput(): FloatArray {
        val result = FloatArray(size * AXES)
        val oldest = if (isFull) next else 0
        for (i in 0 until size) {
            val from = ((oldest + i) % capacity) * AXES
            values.copyInto(result, destinationOffset = i * AXES, startIndex = from, endIndex = from + AXES)
        }
        return result
    }

    fun clear() {
        next = 0
        size = 0
    }

    private companion object {
        const val AXES = 3
    }
}
