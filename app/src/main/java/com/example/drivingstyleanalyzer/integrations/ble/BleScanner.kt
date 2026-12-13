package com.example.drivingstyleanalyzer.integrations.ble

interface BleScanner {
    suspend fun scan(): List<BleDevice>
}
