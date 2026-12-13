package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Telemetry waiting to be (or already) sent to the cloud: Room is the outbox, Firebase the destination. */
@Entity(tableName = "telemetry_outbox", indices = [Index("synced")])
data class TelemetryOutboxRecord(
    val type: String,
    val timestampMs: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val synced: Boolean = false,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)
