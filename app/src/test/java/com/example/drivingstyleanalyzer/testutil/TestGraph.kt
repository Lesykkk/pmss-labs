package com.example.drivingstyleanalyzer.testutil

import com.example.drivingstyleanalyzer.integrations.ble.MockBleConnector
import com.example.drivingstyleanalyzer.integrations.ble.MockBleScanner
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerSample
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.repositories.control.ControlRepository
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetryRepository
import com.example.drivingstyleanalyzer.services.actuators.ActuatorService
import com.example.drivingstyleanalyzer.services.ai.AiService
import com.example.drivingstyleanalyzer.services.ble.BleService
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.monitoring.MonitoringService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import javax.inject.Provider

/** The same object graph Hilt builds, but with fakes at the edges (sensor, Room, Firebase, TFLite, motor). */
class TestGraph(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    initialSettings: DrivingSettings = DrivingSettings(),
    sensorAvailable: Boolean = true
) {
    val errors = ErrorReporter()
    val clock = FakeClock()
    val settings = FakeSettings(initialSettings)
    val sensor = FakeAccelerationSource(sensorAvailable)
    val device = FakeActuatorDevice()
    val controlApi = FakeControlApi()
    val telemetryApi = FakeTelemetryApi()
    val sensorDao = FakeSensorDao()
    val telemetryDao = FakeTelemetryDao()
    val classifier = FakeClassifier()

    val history = HistoryRepository(sensorDao, errors, scope)
    val telemetry = TelemetryRepository(telemetryApi, telemetryDao, "device-1", errors, scope)
    val control = ControlRepository(controlApi)
    val actuators = ActuatorService(device, control, history, errors, clock, scope)
    val ble = BleService(MockBleScanner(scanDurationMs = 0), MockBleConnector(0, 0), scope)
    val ai = AiService(Provider { classifier }, settings, errors, scope, dispatcher)
    val monitoring = MonitoringService(sensor, telemetry, ble, actuators, history, ai, settings, errors, clock, scope)

    private var timeNs = 0L

    /** Emits [count] samples 20 ms apart (50 Hz, like SENSOR_DELAY_GAME). */
    fun emit(x: Float = 0f, y: Float = 9.8f, z: Float = 0.8f, count: Int = 1) = repeat(count) {
        sensor.samples.tryEmit(AccelerometerSample(x, y, z, timeNs))
        timeNs += 20_000_000L
        clock.now += 20
    }
}
