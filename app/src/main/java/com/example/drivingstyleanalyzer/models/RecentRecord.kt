package com.example.drivingstyleanalyzer.models

/** One row of the dashboard's "latest records" list: a stored sample or an actuator event. */
sealed interface RecentRecord {
    val timestampMs: Long

    data class Sample(override val timestampMs: Long, val acceleration: Acceleration) : RecentRecord

    data class Event(val id: Long, val event: ActuatorEvent) : RecentRecord {
        override val timestampMs: Long get() = event.timestampMs
    }
}
