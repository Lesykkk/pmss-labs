package com.example.drivingstyleanalyzer.services.ble

import com.example.drivingstyleanalyzer.integrations.ble.BleDevice
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.integrations.ble.MockBleConnector
import com.example.drivingstyleanalyzer.integrations.ble.MockBleScanner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BleServiceTest {
    private val device = BleDevice("DriveHub-Mock", "00:11:22:33:44:55")

    /** The BLE loops live in backgroundScope, which advanceUntilIdle does not wait for. */
    private fun TestScope.settle() {
        advanceTimeBy(10_000)
        runCurrent()
    }

    @Test
    fun scanConnectSendDisconnect() = runTest {
        val ble = BleService(MockBleScanner(100), MockBleConnector(100, 50), backgroundScope)
        ble.scan()
        assertEquals(ConnectionState.SCANNING, ble.state.value.connection)
        ble.scan() // ignored while scanning
        settle()
        assertEquals(listOf(device), ble.state.value.devices)

        ble.connect(device)
        assertEquals(ConnectionState.CONNECTING, ble.state.value.connection)
        settle()
        assertEquals(ConnectionState.CONNECTED, ble.state.value.connection)

        ble.send("ALERT:ANOMALY:90")
        runCurrent()
        assertEquals(ConnectionState.DATA_TRANSFER, ble.state.value.connection)
        settle()
        assertEquals(ConnectionState.CONNECTED, ble.state.value.connection)
        val log = ble.state.value.log.map { it.message }
        assertTrue(log.any { it.startsWith("TX") && "ALERT:ANOMALY:90" in it })
        assertTrue(log.any { it.startsWith("ACK") })

        ble.disconnect()
        assertEquals(ConnectionState.DISCONNECTED, ble.state.value.connection)
        assertNull(ble.state.value.connectedDevice)
    }

    @Test
    fun packetWithoutLinkIsLoggedNotSent() = runTest {
        val ble = BleService(MockBleScanner(0), MockBleConnector(0, 0), backgroundScope)
        ble.send("TURN:1")
        settle()
        assertTrue(ble.state.value.log.single().message.startsWith("Not sent"))
        ble.disconnect() // nothing to disconnect: ignored
        assertEquals(1, ble.state.value.log.size)
    }

    @Test
    fun disconnectDuringTransferIsHandled() = runTest {
        val ble = BleService(MockBleScanner(0), MockBleConnector(0, 1_000), backgroundScope)
        ble.connect(device)
        settle()
        ble.send("BRAKING:1")
        advanceTimeBy(500)
        ble.disconnect()
        settle()
        assertEquals(ConnectionState.DISCONNECTED, ble.state.value.connection)
        assertTrue(ble.state.value.log.any { it.message.startsWith("Send failed") })
    }

    @Test
    fun logIsCapped() = runTest {
        val ble = BleService(MockBleScanner(0), MockBleConnector(0, 0), backgroundScope)
        repeat(150) { ble.send("P$it") }
        settle()
        assertEquals(100, ble.state.value.log.size)
    }
}
