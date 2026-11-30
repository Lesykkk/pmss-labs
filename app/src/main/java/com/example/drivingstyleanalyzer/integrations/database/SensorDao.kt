package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SensorDao {
    @Insert
    abstract suspend fun insertSample(sample: SensorRecord): Long

    @Insert
    abstract suspend fun insertActuatorEvent(event: ActuatorRecord)

    @Transaction
    open suspend fun insertSampleWithEvent(sample: SensorRecord, event: ActuatorRecord) {
        val sampleId = insertSample(sample)
        insertActuatorEvent(event.copy(sensorRecordId = sampleId))
    }

    @Query("SELECT * FROM sensor_records ORDER BY timestamp DESC, id DESC LIMIT :limit")
    abstract fun observeRecentSamples(limit: Int): Flow<List<SensorRecord>>

    @Query("SELECT * FROM actuator_records ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    abstract fun observeRecentEvents(limit: Int): Flow<List<ActuatorRecord>>
}
