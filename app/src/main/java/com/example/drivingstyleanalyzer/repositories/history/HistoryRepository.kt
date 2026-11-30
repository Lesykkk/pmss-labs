package com.example.drivingstyleanalyzer.repositories.history

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.drivingstyleanalyzer.integrations.database.ActuatorRecord
import com.example.drivingstyleanalyzer.integrations.database.SensorDao
import com.example.drivingstyleanalyzer.integrations.database.SensorRecord
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.ActuatorEvent
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.HistoryEvent
import com.example.drivingstyleanalyzer.models.HistorySample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class HistoryRepository(
    private val dao: SensorDao,
    private val scope: CoroutineScope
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
            if (event == null) {
                dao.insertSample(record)
            } else {
                dao.insertSampleWithEvent(record, ActuatorRecord(event))
            }
        }
    }

    fun recordActuatorEvent(event: ActuatorEvent) {
        write { dao.insertActuatorEvent(ActuatorRecord(event)) }
    }

    fun observeSamples(limit: Int) = dao.observeRecentSamples(limit)
        .distinctUntilChanged()
        .map { records ->
            records.asReversed().map { record ->
                HistorySample(record.timestamp, Acceleration(record.x, record.y, record.z))
            }
        }

    fun observeEvents(limit: Int) = dao.observeRecentEvents(limit)
        .distinctUntilChanged()
        .map { records -> records.map { HistoryEvent(it.id, it.event) } }

    private fun write(operation: suspend () -> Unit) {
        scope.launch {
            try {
                operation()
                _writeFailed.value = false
            } catch (error: SQLiteException) {
                _writeFailed.value = true
                Log.e(TAG, "Could not save driving history", error)
            }
        }
    }

    private companion object {
        const val TAG = "HistoryRepository"
    }
}
