package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sensor_records", indices = [Index("timestamp")])
data class SensorRecord(
    val timestamp: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val actionTriggered: Boolean,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)
