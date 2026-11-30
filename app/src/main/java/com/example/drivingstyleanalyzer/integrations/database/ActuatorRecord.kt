package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.drivingstyleanalyzer.models.ActuatorEvent

@Entity(
    tableName = "actuator_records",
    foreignKeys = [
        ForeignKey(
            entity = SensorRecord::class,
            parentColumns = ["id"],
            childColumns = ["sensorRecordId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("timestampMs"), Index("sensorRecordId")]
)
data class ActuatorRecord(
    @Embedded val event: ActuatorEvent,
    val sensorRecordId: Long? = null,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)
