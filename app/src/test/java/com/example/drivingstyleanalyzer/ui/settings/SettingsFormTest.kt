package com.example.drivingstyleanalyzer.ui.settings

import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsFormTest {
    private val settings = DrivingSettings(3.5f, 4f, 70, 5, listOf(SmartRule(2, RuleAxis.Y, 12.5f, RuleAction.FLASHLIGHT, false)))

    @Test
    fun roundTrip() {
        val form = SettingsForm.fromSettings(settings)
        assertEquals("3,5", form.braking.text)
        assertEquals("12,5", form.rules.single().threshold.text)
        assertEquals(settings, SettingsForm.toSettings(form))
    }

    @Test
    fun anyInvalidFieldGivesNull() {
        val form = SettingsForm.fromSettings(settings)
        assertNull(SettingsForm.toSettings(form.copy(braking = FieldState("x"))))
        assertNull(SettingsForm.toSettings(form.copy(turn = FieldState(""))))
        assertNull(SettingsForm.toSettings(form.copy(confidence = FieldState("49"))))
        assertNull(SettingsForm.toSettings(form.copy(cooldown = FieldState("61"))))
        assertNull(SettingsForm.toSettings(form.copy(rules = listOf(form.rules.single().copy(threshold = FieldState("41"))))))
    }

    @Test
    fun fieldLookupAndValidation() {
        val state = SettingsState(braking = FieldState("1"), turn = FieldState("2"), confidence = FieldState("3"), cooldown = FieldState("4"))
        assertEquals("1", state.field(SettingsField.BRAKING_THRESHOLD).text)
        assertEquals("2", state.field(SettingsField.TURN_THRESHOLD).text)
        assertEquals("3", state.field(SettingsField.ANOMALY_CONFIDENCE).text)
        assertEquals("4", state.field(SettingsField.ALERT_COOLDOWN).text)
        assertNull(SettingsForm.validate("7", SettingsField.TURN_THRESHOLD).error)
    }

    @Test(expected = IllegalStateException::class)
    fun ruleThresholdIsNotATopLevelField() {
        SettingsState().field(SettingsField.RULE_THRESHOLD)
    }
}
