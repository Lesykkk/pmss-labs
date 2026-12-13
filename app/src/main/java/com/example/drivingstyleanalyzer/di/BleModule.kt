package com.example.drivingstyleanalyzer.di

import com.example.drivingstyleanalyzer.integrations.ble.BleScanner
import com.example.drivingstyleanalyzer.integrations.ble.IBleConnector
import com.example.drivingstyleanalyzer.integrations.ble.MockBleConnector
import com.example.drivingstyleanalyzer.integrations.ble.MockBleScanner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The car hub is simulated (Mock-IoT); a real GATT client would be bound here instead. */
@Module
@InstallIn(SingletonComponent::class)
object BleModule {
    @Provides
    fun scanner(): BleScanner = MockBleScanner()

    @Provides
    fun connector(): IBleConnector = MockBleConnector()
}
