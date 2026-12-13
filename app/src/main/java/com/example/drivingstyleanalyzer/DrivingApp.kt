package com.example.drivingstyleanalyzer

import android.app.Application
import androidx.room.Room
import com.example.drivingstyleanalyzer.integrations.actuators.SmartActuator
import com.example.drivingstyleanalyzer.integrations.database.DrivingDatabase
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseControlClient
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseTelemetryClient
import com.example.drivingstyleanalyzer.integrations.ml.DrivingStyleClassifier
import com.example.drivingstyleanalyzer.repositories.control.ControlRepository
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.UUID

class DrivingApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val firebaseDatabase by lazy { FirebaseDatabase.getInstance() }
    private val control by lazy { ControlRepository(FirebaseControlClient(firebaseDatabase)) }
    private val localDatabase by lazy {
        Room.databaseBuilder(this, DrivingDatabase::class.java, DrivingDatabase.NAME).build()
    }

    val history by lazy { HistoryRepository(localDatabase.sensorDao(), appScope) }

    /** One TFLite interpreter for the whole app; created lazily on the first inference (off the main thread). */
    val styleClassifier by lazy { DrivingStyleClassifier(this) }

    fun actuatorService(scope: CoroutineScope) = ActuatorService(SmartActuator(this), control, history, scope)

    val telemetry by lazy {
        val preferences = getSharedPreferences("telemetry", MODE_PRIVATE)
        val deviceId = preferences.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            preferences.edit().putString("device_id", it).apply()
        }
        TelemetryRepository(
            client = FirebaseTelemetryClient(firebaseDatabase),
            deviceId = deviceId,
            scope = appScope
        )
    }
}
