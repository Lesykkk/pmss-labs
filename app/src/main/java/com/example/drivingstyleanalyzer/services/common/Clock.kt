package com.example.drivingstyleanalyzer.services.common

/** Wall-clock time, replaceable in tests. */
fun interface Clock {
    fun nowMs(): Long
}
