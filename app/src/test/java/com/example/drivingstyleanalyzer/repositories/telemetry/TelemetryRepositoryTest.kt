package com.example.drivingstyleanalyzer.repositories.telemetry

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.TelemetryRecord
import com.example.drivingstyleanalyzer.models.TelemetryType
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.testutil.FakeTelemetryApi
import com.example.drivingstyleanalyzer.testutil.FakeTelemetryDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Integration scenario "loss of connection" on the data layer. */
@OptIn(ExperimentalCoroutinesApi::class)
class TelemetryRepositoryTest {
    private val api = FakeTelemetryApi()
    private val dao = FakeTelemetryDao()
    private val errors = ErrorReporter()

    private fun TestScope.repository() = TelemetryRepository(api, dao, "device-1", errors, backgroundScope)

    private fun record(type: TelemetryType = TelemetryType.BRAKING, time: Long = 1L) =
        TelemetryRecord(type, Acceleration(0.1f, -4f, 0.8f), time)

    @Test
    fun offlineRecordsWaitInRoomAndAreSentAfterReconnect() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        repeat(5) { repository.save(record(time = it.toLong()), 0L) }

        assertTrue(api.written.isEmpty())
        assertEquals(5, repository.sync.value.pendingCount)
        assertEquals(SyncStatus.PENDING, repository.sync.value.status)

        api.connected.value = true
        assertEquals(5, api.written.size)
        assertEquals((0L..4L).toList(), api.written.map { it.timestamp })
        assertEquals("device-1", api.written.first().deviceId)
        assertEquals("BRAKING", api.written.first().type)
        assertEquals(0, repository.sync.value.pendingCount)
        assertEquals(5, repository.sync.value.confirmedCount)
        assertEquals(SyncStatus.SYNCED, repository.sync.value.status)
    }

    @Test
    fun onlineRecordIsSentAtOnce() = runTest(UnconfinedTestDispatcher()) {
        api.connected.value = true
        val repository = repository()
        repository.save(record(TelemetryType.ANOMALY), 0L)
        assertEquals(listOf("ANOMALY"), api.written.map { it.type })
        assertEquals(1, repository.sync.value.confirmedCount)
    }

    @Test
    fun recordInFlightIsNotSentTwice() = runTest(UnconfinedTestDispatcher()) {
        api.connected.value = true
        api.autoComplete = false
        val repository = repository()
        repository.save(record(time = 1L), 0L)
        repository.save(record(time = 2L), 0L)
        assertEquals(listOf(1L, 2L), api.written.map { it.timestamp })
        assertEquals(SyncStatus.SYNCING, repository.sync.value.status)

        api.completeAll()
        assertEquals(2, api.written.size)
        assertEquals(0, repository.sync.value.pendingCount)
    }

    @Test
    fun accelerationIsThrottledToOneRecordInFiveSeconds() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        repository.save(record(TelemetryType.ACCELERATION), 0L)
        repository.save(record(TelemetryType.ACCELERATION), 4_999_000_000L)
        repository.save(record(TelemetryType.ACCELERATION), 5_000_000_000L)
        repository.save(record(TelemetryType.BRAKING), 5_000_000_001L)
        assertEquals(3, dao.records.value.size)
    }

    @Test
    fun rejectedWriteStaysInTheOutbox() = runTest(UnconfinedTestDispatcher()) {
        api.failWith = IllegalStateException("Permission denied")
        api.connected.value = true
        val repository = repository()
        repository.save(record(), 0L)
        assertTrue(repository.sync.value.lastWriteFailed)
        assertEquals(SyncStatus.FAILED, repository.sync.value.status)
        assertEquals(1, repository.sync.value.pendingCount)

        api.failWith = null
        api.connected.value = false
        api.connected.value = true // reconnect retries
        assertEquals(0, repository.sync.value.pendingCount)
        assertFalse(repository.sync.value.lastWriteFailed)
    }

    @Test
    fun fullDiskIsReportedOnce() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { errors.messages.collect { messages += it } }
        dao.failure = SQLiteFullException("disk full")
        repeat(3) { repository.save(record(), 0L) }
        dao.failure = SQLiteException("broken")
        repository.save(record(), 0L)
        assertEquals(listOf(UserMessage.STORAGE_FULL, UserMessage.GENERIC), messages)
    }

    @Test
    fun brokenConnectionStreamIsLogged() = runTest(UnconfinedTestDispatcher()) {
        val broken = object : com.example.drivingstyleanalyzer.integrations.firebase.TelemetryApi by api {
            override val connected = flow<Boolean> { throw IllegalStateException("no firebase") }
        }
        val repository = TelemetryRepository(broken, dao, "d", errors, backgroundScope)
        assertTrue(repository.sync.value.lastWriteFailed)
    }

    @Test
    fun syncStatusPriorities() {
        assertEquals(SyncStatus.IDLE, TelemetrySync().status)
        assertEquals(SyncStatus.PENDING, TelemetrySync(connected = false, pendingCount = 1, lastWriteFailed = true).status)
        assertEquals(SyncStatus.FAILED, TelemetrySync(connected = true, pendingCount = 1, lastWriteFailed = true).status)
        assertEquals(SyncStatus.SYNCING, TelemetrySync(connected = true, pendingCount = 1).status)
        assertEquals(SyncStatus.SYNCED, TelemetrySync(connected = true, confirmedCount = 1).status)
    }
}
