package com.example.drivingstyleanalyzer.integrations.ble

import kotlinx.coroutines.delay

class MockBleScanner(private val scanDurationMs: Long = 2_000L) : BleScanner {
    override suspend fun scan(): List<BleDevice> {
        delay(scanDurationMs)
        return listOf(BleDevice(BleProfile.DEVICE_NAME, BleProfile.DEVICE_ADDRESS))
    }
}
