package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DrivingDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun chartFlowUpdatesAndReturnsLatestSamplesInTimeOrder() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, DrivingDatabase::class.java).build().useDatabase { database ->
            val history = HistoryRepository(database.sensorDao(), ErrorReporter(), this)
            val samples = history.observeSamples(limit = 2)
            val initial = CompletableDeferred<List<HistorySample>>()
            val updated = async {
                samples.onEach { initial.complete(it) }.first { records ->
                    records.map { it.timestampMs } == listOf(2_000L, 3_000L)
                }
            }
            assertTrue(withTimeout(5_000) { initial.await() }.isEmpty())

            history.recordSample(HistorySample(1_000, Acceleration(y = 1f)), event = null)
            history.recordSample(HistorySample(3_000, Acceleration(y = -4f)), event = null)
            history.recordSample(HistorySample(2_000, Acceleration(x = 1f, y = 2f, z = 3f)), event = null)

            val latest = withTimeout(5_000) { updated.await() }
            assertEquals(Acceleration(x = 1f, y = 2f, z = 3f), latest.first().acceleration)
        }
    }

    @Test
    fun samplesAndActuatorEventsSurviveReopeningDatabase() = runBlocking {
        val databaseName = "history-test-${UUID.randomUUID()}.db"
        val automatic = ActuatorEvent(1_000, ActuatorAction.TURN_ALERT, ActuatorEventSource.DRIVING, ActuatorResult.APPLIED)
        val failed = ActuatorEvent(2_000, ActuatorAction.BRAKING_ALERT, ActuatorEventSource.DRIVING, ActuatorResult.FAILED)
        val manual = ActuatorEvent(3_000, ActuatorAction.TEST_VIBRATION, ActuatorEventSource.MANUAL, ActuatorResult.SIMULATED)

        try {
            Room.databaseBuilder(context, DrivingDatabase::class.java, databaseName).build().useDatabase { database ->
                val history = HistoryRepository(database.sensorDao(), ErrorReporter(), this)
                history.recordSample(HistorySample(1_000, Acceleration(x = 4f)), automatic)
                history.recordSample(HistorySample(2_000, Acceleration(y = -4f)), failed)
                history.recordActuatorEvent(manual)
                withTimeout(5_000) { history.observeEvents(3).first { it.size == 3 } }
            }

            Room.databaseBuilder(context, DrivingDatabase::class.java, databaseName).build().useDatabase { database ->
                val dao = database.sensorDao()
                val samples = dao.observeRecentSamples(3).first()
                val events = dao.observeRecentEvents(3).first()

                assertEquals(listOf(manual, failed, automatic), events.map { it.event })
                assertFalse(samples[0].actionTriggered)
                assertTrue(samples[1].actionTriggered)
                assertNull(events[0].sensorRecordId)
                assertEquals(samples[0].id, events[1].sensorRecordId)
                assertEquals(samples[1].id, events[2].sensorRecordId)
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    private inline fun DrivingDatabase.useDatabase(block: (DrivingDatabase) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }
}
