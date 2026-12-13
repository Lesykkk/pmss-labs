package com.example.drivingstyleanalyzer.di

import com.example.drivingstyleanalyzer.integrations.actuators.ActuatorDevice
import com.example.drivingstyleanalyzer.integrations.actuators.SmartActuator
import com.example.drivingstyleanalyzer.integrations.firebase.ControlApi
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseControlClient
import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseTelemetryClient
import com.example.drivingstyleanalyzer.integrations.firebase.TelemetryApi
import com.example.drivingstyleanalyzer.integrations.ml.DrivingStyleClassifier
import com.example.drivingstyleanalyzer.integrations.ml.StyleClassifier
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerationSource
import com.example.drivingstyleanalyzer.integrations.sensors.AccelerometerReader
import com.example.drivingstyleanalyzer.repositories.settings.SettingsProvider
import com.example.drivingstyleanalyzer.repositories.settings.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Interfaces → their Android implementations. Tests use fakes instead. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds
    @Singleton
    abstract fun accelerationSource(impl: AccelerometerReader): AccelerationSource

    @Binds
    @Singleton
    abstract fun actuatorDevice(impl: SmartActuator): ActuatorDevice

    @Binds
    @Singleton
    abstract fun telemetryApi(impl: FirebaseTelemetryClient): TelemetryApi

    @Binds
    @Singleton
    abstract fun controlApi(impl: FirebaseControlClient): ControlApi

    @Binds
    @Singleton
    abstract fun styleClassifier(impl: DrivingStyleClassifier): StyleClassifier

    @Binds
    abstract fun settingsProvider(impl: SettingsRepository): SettingsProvider
}
