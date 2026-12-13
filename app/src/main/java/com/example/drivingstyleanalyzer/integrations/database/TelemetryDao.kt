package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TelemetryDao {
    @Insert
    suspend fun insert(record: TelemetryOutboxRecord): Long

    @Query("SELECT * FROM telemetry_outbox WHERE synced = 0 ORDER BY id LIMIT :limit")
    suspend fun pending(limit: Int): List<TelemetryOutboxRecord>

    @Query("SELECT COUNT(*) FROM telemetry_outbox WHERE synced = 0")
    fun observePendingCount(): Flow<Int>

    @Query("UPDATE telemetry_outbox SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    /** Keeps only the newest [keep] records that are already in the cloud. */
    @Query(
        "DELETE FROM telemetry_outbox WHERE synced = 1 AND id NOT IN " +
            "(SELECT id FROM telemetry_outbox WHERE synced = 1 ORDER BY id DESC LIMIT :keep)"
    )
    suspend fun trimSynced(keep: Int)
}
