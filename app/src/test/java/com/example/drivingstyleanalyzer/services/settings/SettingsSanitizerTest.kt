package com.example.drivingstyleanalyzer.services.settings

import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.SmartRule
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSanitizerTest {
    @Test
    fun validSettingsStayTheSame() {
        val settings = DrivingSettings(4f, 5.5f, 70, 10, listOf(SmartRule(1, threshold = 12f)))
        assertEquals(settings, SettingsSanitizer.sanitize(settings))
    }

    @Test
    fun outOfRangeValuesAreClamped() {
        val clean = SettingsSanitizer.sanitize(
            DrivingSettings(-5f, 100f, 10, 1_000, listOf(SmartRule(1, threshold = 0f), SmartRule(2, threshold = 500f)))
        )
        assertEquals(1f, clean.brakingThreshold)
        assertEquals(15f, clean.turnThreshold)
        assertEquals(50, clean.anomalyConfidencePercent)
        assertEquals(60, clean.alertCooldownSeconds)
        assertEquals(listOf(1f, 40f), clean.rules.map { it.threshold })
    }

    @Test
    fun nanAndInfinityFallBackToDefaults() {
        val clean = SettingsSanitizer.sanitize(
            DrivingSettings(Float.NaN, Float.POSITIVE_INFINITY, rules = listOf(SmartRule(1, threshold = Float.NaN)))
        )
        assertEquals(3f, clean.brakingThreshold)
        assertEquals(3f, clean.turnThreshold)
        assertEquals(10f, clean.rules.single().threshold)
    }

    @Test
    fun duplicateAndExtraRulesAreDropped() {
        val rules = (1L..8L).map { SmartRule(it) } + SmartRule(1)
        val clean = SettingsSanitizer.sanitize(DrivingSettings(rules = rules))
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), clean.rules.map { it.id })
    }
}
