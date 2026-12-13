package com.example.drivingstyleanalyzer.repositories.telemetry

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import com.example.drivingstyleanalyzer.di.ApplicationScope
import com.example.drivingstyleanalyzer.di.DeviceId
import com.example.drivingstyleanalyzer.integrations.database.TelemetryDao
import com.example.drivingstyleanalyzer.integrations.database.TelemetryOutboxRecord
import com.example.drivingstyleanalyzer.integrations.firebase.TelemetryApi
import com.example.drivingstyleanalyzer.integrations.firebase.TelemetryPayload
import com.example.drivingstyleanalyzer.models.TelemetryRecord
import com.example.drivingstyleanalyzer.models.TelemetryType
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Store-and-forward telemetry: every record goes to the Room outbox first and is sent to
 * Firebase only while the connection is up. Without network the outbox grows; after the
 * connection comes back everything is sent in order and marked as synced.
 */
@Singleton
class TelemetryRepository @Inject constructor(
    private val api: TelemetryApi,
    private val dao: TelemetryDao,
    @DeviceId private val deviceId: String,
    private val errors: ErrorReporter,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val _sync = MutableStateFlow(TelemetrySync())
    val sync = _sync.asStateFlow()
    private var lastSampleNs: Long? = null
    private val inFlight = mutableSetOf<Long>()
    private val flushRequests = Channel<Unit>(Channel.CONFLATED)
    private var storageFullReported = false

    init {
        scope.launch {
            api.connected
                .catch { error ->
                    errors.logOnly(TAG, "Could not observe Firebase connection", error)
                    _sync.update { it.copy(lastWriteFailed = true) }
                }
                .collect { connected ->
                    _sync.update { it.copy(connected = connected) }
                    if (connected) flushRequests.trySend(Unit)
                }
        }
        scope.launch {
            dao.observePendingCount()
                .catch { error -> errors.logOnly(TAG, "Could not count the outbox", error) }
                .collect { count -> _sync.update { it.copy(pendingCount = count) } }
        }
        scope.launch { for (request in flushRequests) flush() }
    }

    fun save(record: TelemetryRecord, sampleTimeNs: Long) {
        if (record.type == TelemetryType.ACCELERATION) {
            val previous = lastSampleNs
            if (previous != null && sampleTimeNs - previous < SAMPLE_INTERVAL_NS) return
            lastSampleNs = sampleTimeNs
        }
        val entity = TelemetryOutboxRecord(
            type = record.type.name,
            timestampMs = record.timestampMs,
            x = record.acceleration.x,
            y = record.acceleration.y,
            z = record.acceleration.z
        )
        scope.launch {
            try {
                dao.insert(entity)
                storageFullReported = false
                flushRequests.trySend(Unit)
            } catch (error: SQLiteFullException) {
                if (!storageFullReported) errors.report(TAG, "Disk is full, telemetry dropped", error, UserMessage.STORAGE_FULL)
                storageFullReported = true
            } catch (error: SQLiteException) {
                errors.report(TAG, "Could not queue telemetry", error)
            }
        }
    }

    private suspend fun flush() {
        if (!_sync.value.connected) return
        val batch = try {
            dao.pending(BATCH_SIZE)
        } catch (error: SQLiteException) {
            errors.logOnly(TAG, "Could not read the outbox", error)
            return
        }
        batch.filter { inFlight.add(it.id) }.forEach { record ->
            val payload = TelemetryPayload(deviceId, record.type, record.timestampMs, record.x, record.y, record.z)
            api.write(payload) { result -> scope.launch { onWritten(record.id, result) } }
        }
    }

    private suspend fun onWritten(id: Long, result: Result<Unit>) {
        inFlight.remove(id)
        result.exceptionOrNull()?.let { error ->
            errors.logOnly(TAG, "Firebase rejected telemetry #$id", error)
            _sync.update { it.copy(lastWriteFailed = true) }
            return
        }
        try {
            dao.markSynced(id)
            _sync.update { it.copy(confirmedCount = it.confirmedCount + 1, lastWriteFailed = false) }
            if (inFlight.isEmpty()) {
                dao.trimSynced(KEEP_SYNCED)
                flushRequests.trySend(Unit)
            }
        } catch (error: SQLiteException) {
            errors.logOnly(TAG, "Could not mark telemetry #$id as synced", error)
        }
    }

    private companion object {
        const val TAG = "TelemetryRepository"
        const val SAMPLE_INTERVAL_NS = 5_000_000_000L
        const val BATCH_SIZE = 50
        const val KEEP_SYNCED = 200
    }
}
