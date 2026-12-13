package com.example.drivingstyleanalyzer.testutil

import com.example.drivingstyleanalyzer.integrations.actuators.ActuatorDevice
import com.example.drivingstyleanalyzer.integrations.database.ActuatorRecord
import com.example.drivingstyleanalyzer.integrations.database.SensorDao
import com.example.drivingstyleanalyzer.integrations.database.SensorRecord
import com.example.drivingstyleanalyzer.integrations.database.TelemetryDao
import com.example.drivingstyleanalyzer.integrations.database.TelemetryOutboxRecord
import com.example.drivingstyleanalyzer.integrations.firebase.ControlApi
import com.example.drivingstyleanalyzer.integrations.firebase.TelemetryApi
import com.example.drivingstyleanalyzer.integrations.firebase.TelemetryPayload
import com.example.drivingstyleanalyzer.integrations.ml.StyleClassifier
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerationSource
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.repositories.settings.SettingsProvider
import com.example.drivingstyleanalyzer.services.common.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeSettings(initial: DrivingSettings = DrivingSettings()) : SettingsProvider {
    override val settings = MutableStateFlow(initial)
}

class FakeClock(var now: Long = 1_000_000L) : Clock {
    override fun nowMs() = now
}

class FakeActuatorDevice(var result: ActuatorResult = ActuatorResult.APPLIED) : ActuatorDevice {
    var alarms = 0
    val torch = mutableListOf<Boolean>()

    override fun toggleFlashlight(enabled: Boolean): ActuatorResult {
        torch += enabled
        return result
    }

    override fun triggerAlarm(): ActuatorResult {
        alarms++
        return result
    }
}

class FakeAccelerationSource(override val isAvailable: Boolean = true) : AccelerationSource {
    val samples = MutableSharedFlow<AccelerometerSample>(extraBufferCapacity = 1_000)
    var failure: Throwable? = null
    var subscriptions = 0

    override fun readings(): Flow<AccelerometerSample> {
        subscriptions++
        return samples.map { sample -> failure?.let { throw it } ?: sample }
    }
}

class FakeTelemetryApi : TelemetryApi {
    override val connected = MutableStateFlow(false)
    val written = mutableListOf<TelemetryPayload>()
    /** When false, callbacks are kept until [completeAll] — like a write still on its way. */
    var autoComplete = true
    var failWith: Throwable? = null
    private val waiting = mutableListOf<(Result<Unit>) -> Unit>()

    override fun write(payload: TelemetryPayload, onComplete: (Result<Unit>) -> Unit) {
        written += payload
        if (autoComplete) onComplete(result()) else waiting += onComplete
    }

    fun completeAll() {
        val callbacks = waiting.toList()
        waiting.clear()
        callbacks.forEach { it(result()) }
    }

    private fun result(): Result<Unit> = failWith?.let { Result.failure(it) } ?: Result.success(Unit)
}

class FakeControlApi : ControlApi {
    override val flashlightValues = MutableSharedFlow<Any?>(replay = 1)
}

class FakeClassifier(var style: DrivingStyle = DrivingStyle.CALM, var confidence: Float = 0.9f) : StyleClassifier {
    val windows = mutableListOf<FloatArray>()
    var failure: Exception? = null

    override fun classify(window: FloatArray): AiInsight {
        failure?.let { throw it }
        windows += window
        val probabilities = DrivingStyle.entries.map { if (it == style) confidence else (1f - confidence) / 2f }
        return AiInsight(style, confidence, probabilities)
    }
}

/** In-memory Room DAO. [failure] makes every write throw (e.g. SQLiteFullException). */
class FakeSensorDao : SensorDao() {
    val samples = MutableStateFlow<List<SensorRecord>>(emptyList())
    val events = MutableStateFlow<List<ActuatorRecord>>(emptyList())
    var failure: RuntimeException? = null
    var readFailure: RuntimeException? = null

    override suspend fun insertSample(sample: SensorRecord): Long {
        failure?.let { throw it }
        val id = samples.value.size + 1L
        samples.value = samples.value + sample.copy(id = id)
        return id
    }

    override suspend fun insertActuatorEvent(event: ActuatorRecord) {
        failure?.let { throw it }
        events.value = events.value + event.copy(id = events.value.size + 1L)
    }

    override fun observeRecentSamples(limit: Int): Flow<List<SensorRecord>> = samples.map { list ->
        readFailure?.let { throw it }
        list.sortedByDescending { it.timestamp }.take(limit)
    }

    override fun observeRecentEvents(limit: Int): Flow<List<ActuatorRecord>> = events.map { list ->
        readFailure?.let { throw it }
        list.sortedByDescending { it.event.timestampMs }.take(limit)
    }
}

class FakeTelemetryDao : TelemetryDao {
    val records = MutableStateFlow<List<TelemetryOutboxRecord>>(emptyList())
    var failure: RuntimeException? = null

    override suspend fun insert(record: TelemetryOutboxRecord): Long {
        failure?.let { throw it }
        val id = (records.value.maxOfOrNull { it.id } ?: 0L) + 1
        records.value = records.value + record.copy(id = id)
        return id
    }

    override suspend fun pending(limit: Int) = records.value.filter { !it.synced }.sortedBy { it.id }.take(limit)

    override fun observePendingCount(): Flow<Int> = records.map { list -> list.count { !it.synced } }

    override suspend fun markSynced(id: Long) {
        records.value = records.value.map { if (it.id == id) it.copy(synced = true) else it }
    }

    override suspend fun trimSynced(keep: Int) {
        val keepIds = records.value.filter { it.synced }.sortedByDescending { it.id }.take(keep).map { it.id }.toSet()
        records.value = records.value.filter { !it.synced || it.id in keepIds }
    }
}
