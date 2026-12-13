package com.example.drivingstyleanalyzer.repositories.settings

import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleCodecTest {
    @Test
    fun roundTrip() {
        val rules = listOf(
            SmartRule(1, RuleAxis.X, 10f, RuleAction.VIBRATION_AND_BLE, true),
            SmartRule(7, RuleAxis.MAGNITUDE, 18.5f, RuleAction.FLASHLIGHT, false)
        )
        assertEquals(rules, RuleCodec.decode(RuleCodec.encode(rules)))
    }

    @Test
    fun emptyListRoundTrip() {
        assertEquals(emptyList<SmartRule>(), RuleCodec.decode(RuleCodec.encode(emptyList())))
    }

    @Test
    fun brokenPartsAreSkipped() {
        val text = "1;X;10.0;VIBRATION;true|garbage|2;W;5;VIBRATION;true|3;Y;abc;VIBRATION;true|" +
            "4;Y;5;BEEP;true|5;Y;5;VIBRATION;maybe|x;Y;5;VIBRATION;true|6;Z;12.0;FLASHLIGHT;false"
        assertEquals(listOf(1L, 6L), RuleCodec.decode(text).map { it.id })
    }
}
