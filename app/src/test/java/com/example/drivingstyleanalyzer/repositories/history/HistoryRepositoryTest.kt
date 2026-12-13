package com.example.drivingstyleanalyzer.repositories.history

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.testutil.FakeSensorDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryRepositoryTest {
    private val dao = FakeSensorDao()
    private val errors = ErrorReporter()
    private fun event(time: Long, result: ActuatorResult = ActuatorResult.APPLIED) =
        ActuatorEvent(time, ActuatorAction.BRAKING_ALERT, ActuatorEventSource.DRIVING, result)

    @Test
    fun sampleWithEventIsLinked() = runTest(UnconfinedTestDispatcher()) {
        val repository = HistoryRepository(dao, errors, backgroundScope)
        repository.recordSample(HistorySample(1L, Acceleration(1f, 2f, 3f)), null)
        repository.recordSample(HistorySample(2L, Acceleration(0f, -4f, 0f)), event(2L))
        repository.recordSample(HistorySample(3L, Acceleration()), event(3L, ActuatorResult.FAILED))

        assertEquals(listOf(false, true, false), dao.samples.value.map { it.actionTriggered })
        assertEquals(listOf(2L, 3L), dao.events.value.map { it.sensorRecordId })
        assertEquals(listOf(1L, 2L, 3L), repository.observeSamples(10).first().map { it.timestampMs })
        assertEquals(listOf(3L, 2L), repository.observeEvents(10).first().map { it.event.timestampMs })
    }

    @Test
    fun recentMixesSamplesAndEventsNewestFirst() = runTest(UnconfinedTestDispatcher()) {
        val repository = HistoryRepository(dao, errors, backgroundScope)
        (1L..4L).forEach { repository.recordSample(HistorySample(it * 10, Acceleration()), null) }
        repository.recordActuatorEvent(event(25L))
        repository.recordActuatorEvent(event(45L))

        val recent = repository.observeRecent(5).first()
        assertEquals(listOf(45L, 40L, 30L, 25L, 20L), recent.map { it.timestampMs })
        assertTrue(recent.first() is RecentRecord.Event)
        assertTrue(recent[1] is RecentRecord.Sample)
    }

    @Test
    fun fullDiskIsReportedOnceWithItsOwnMessage() = runTest(UnconfinedTestDispatcher()) {
        val repository = HistoryRepository(dao, errors, backgroundScope)
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { errors.messages.collect { messages += it } }

        dao.failure = SQLiteFullException("database or disk is full")
        repeat(5) { repository.recordSample(HistorySample(it.toLong(), Acceleration()), null) }
        assertTrue(repository.writeFailed.value)
        assertEquals(listOf(UserMessage.STORAGE_FULL), messages)

        dao.failure = null
        repository.recordActuatorEvent(event(9L))
        assertFalse(repository.writeFailed.value)
    }

    @Test
    fun otherDatabaseErrorsShowGenericMessage() = runTest(UnconfinedTestDispatcher()) {
        val repository = HistoryRepository(dao, errors, backgroundScope)
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { errors.messages.collect { messages += it } }
        dao.failure = SQLiteException("no such table")
        repository.recordActuatorEvent(event(1L))
        assertEquals(listOf(UserMessage.GENERIC), messages)
    }
}
