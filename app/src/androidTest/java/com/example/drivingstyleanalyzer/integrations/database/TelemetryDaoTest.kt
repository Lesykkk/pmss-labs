package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The offline outbox on a real SQLite database. */
@RunWith(AndroidJUnit4::class)
class TelemetryDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        DrivingDatabase::class.java
    ).build()
    private val dao = database.telemetryDao()

    @After
    fun close() = database.close()

    private fun record(time: Long) = TelemetryOutboxRecord("BRAKING", time, 0f, -4f, 0.8f)

    @Test
    fun pendingRecordsComeInOrderUntilSynced() = runBlocking {
        val ids = (1L..5L).map { dao.insert(record(it)) }
        assertEquals(5, dao.observePendingCount().first())
        assertEquals(listOf(1L, 2L, 3L), dao.pending(3).map { it.timestampMs })

        dao.markSynced(ids[0])
        dao.markSynced(ids[1])
        assertEquals(3, dao.observePendingCount().first())
        assertEquals(listOf(3L, 4L, 5L), dao.pending(10).map { it.timestampMs })
    }

    @Test
    fun trimKeepsOnlyNewestSyncedAndAllPending() = runBlocking {
        val ids = (1L..10L).map { dao.insert(record(it)) }
        ids.take(8).forEach { dao.markSynced(it) }
        dao.trimSynced(keep = 3)
        assertEquals(2, dao.pending(10).size)
        assertEquals(2, dao.observePendingCount().first())
        val all = database.query("SELECT COUNT(*) FROM telemetry_outbox", null).use { it.moveToFirst(); it.getInt(0) }
        assertEquals(5, all)
    }
}
