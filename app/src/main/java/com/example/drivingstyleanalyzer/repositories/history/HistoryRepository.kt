package com.example.drivingstyleanalyzer.repositories.history

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import com.example.drivingstyleanalyzer.di.ApplicationScope
import com.example.drivingstyleanalyzer.integrations.database.ActuatorRecord
import com.example.drivingstyleanalyzer.integrations.database.SensorDao
import com.example.drivingstyleanalyzer.integrations.database.SensorRecord
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.HistoryEvent
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepository @Inject constructor(
    private val dao: SensorDao,
    private val errors: ErrorReporter,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val _writeFailed = MutableStateFlow(false)
    val writeFailed = _writeFailed.asStateFlow()

    fun recordSample(sample: HistorySample, event: ActuatorEvent?) {
        val record = SensorRecord(
            timestamp = sample.timestampMs,
            x = sample.acceleration.x,
            y = sample.acceleration.y,
            z = sample.acceleration.z,
            actionTriggered = event != null && event.result != ActuatorResult.FAILED
        )
        write {
            if (event == null) dao.insertSample(record) else dao.insertSampleWithEvent(record, ActuatorRecord(event))
        }
    }

    fun recordActuatorEvent(event: ActuatorEvent) {
        write { dao.insertActuatorEvent(ActuatorRecord(event)) }
    }

    fun observeSamples(limit: Int): Flow<List<HistorySample>> = dao.observeRecentSamples(limit)
        .distinctUntilChanged()
        .map { records -> records.asReversed().map { HistorySample(it.timestamp, Acceleration(it.x, it.y, it.z)) } }

    fun observeEvents(limit: Int): Flow<List<HistoryEvent>> = dao.observeRecentEvents(limit)
        .distinctUntilChanged()
        .map { records -> records.map { HistoryEvent(it.id, it.event) } }

    /** Newest samples and events together, newest first (dashboard). */
    fun observeRecent(limit: Int): Flow<List<RecentRecord>> =
        combine(observeSamples(limit), observeEvents(limit)) { samples, events ->
            (samples.map { RecentRecord.Sample(it.timestampMs, it.acceleration) } +
                events.map { RecentRecord.Event(it.id, it.event) })
                .sortedByDescending { it.timestampMs }
                .take(limit)
        }

    private fun write(operation: suspend () -> Unit) {
        scope.launch {
            try {
                operation()
                _writeFailed.value = false
            } catch (error: SQLiteFullException) {
                // Defence question: no space left — stop pretending it was saved and tell the user why.
                if (!_writeFailed.value) errors.report(TAG, "Disk is full, history not saved", error, UserMessage.STORAGE_FULL)
                _writeFailed.value = true
            } catch (error: SQLiteException) {
                if (!_writeFailed.value) errors.report(TAG, "Could not save driving history", error)
                _writeFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "HistoryRepository"
    }
}
