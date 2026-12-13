package com.example.drivingstyleanalyzer.ui.common

import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.repositories.telemetry.SyncStatus
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.Teal
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every enum value has a text and colour, so a new value cannot silently show nothing. */
class LooksTest {
    @Test
    fun drivingStylesHaveDistinctColours() {
        assertEquals(Teal, DrivingStyle.CALM.look().color)
        assertEquals(Orange, DrivingStyle.AGGRESSIVE.look().color)
        assertEquals(Red, DrivingStyle.ANOMALY.look().color)
        assertEquals(R.string.style_unknown, (null as DrivingStyle?).look().label)
    }

    @Test
    fun everyEnumValueHasALook() {
        assertEquals(ActuatorAction.entries.size, ActuatorAction.entries.map { it.look().title }.distinct().size)
        assertEquals(3, ActuatorEventSource.entries.map { it.label() }.distinct().size)
        assertEquals(3, ActuatorResult.entries.map { it.label() }.distinct().size)
        assertEquals(SyncStatus.entries.size, SyncStatus.entries.map { it.look().text }.distinct().size)
        assertEquals(ConnectionState.entries.size, ConnectionState.entries.map { it.look().text }.distinct().size)
        assertEquals(UserMessage.entries.size, UserMessage.entries.map { it.text() }.distinct().size)
        assertEquals(R.string.record_sample, SampleLook.title)
    }
}
