package com.example.drivingstyleanalyzer

import android.app.Application
import com.example.drivingstyleanalyzer.integrations.actuators.SmartActuator
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseControlClient
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseTelemetryClient
import com.example.drivingstyleanalyzer.repositories.control.ControlRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.UUID

class DrivingApp : Application() {
    private val database by lazy { FirebaseDatabase.getInstance() }
    private val control by lazy { ControlRepository(FirebaseControlClient(database)) }

    fun actuatorService(scope: CoroutineScope) = ActuatorService(SmartActuator(this), control, scope)

    val telemetry by lazy {
        val preferences = getSharedPreferences("telemetry", MODE_PRIVATE)
        val deviceId = preferences.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            preferences.edit().putString("device_id", it).apply()
        }
        TelemetryRepository(
            client = FirebaseTelemetryClient(database),
            deviceId = deviceId,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        )
    }
}
