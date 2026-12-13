package com.example.drivingstyleanalyzer.ui.settings

import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.services.settings.FieldError
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.services.settings.SettingsSanitizer

/** What the user typed into one text field and why it cannot be saved (if so). */
data class FieldState(val text: String, val error: FieldError? = null)

data class RuleForm(
    val id: Long,
    val axis: RuleAxis,
    val threshold: FieldState,
    val action: RuleAction,
    val enabled: Boolean
)

data class SettingsState(
    val braking: FieldState = FieldState("3"),
    val turn: FieldState = FieldState("3"),
    val confidence: FieldState = FieldState("60"),
    val cooldown: FieldState = FieldState("3"),
    val rules: List<RuleForm> = emptyList(),
    /** The form differs from what is stored. */
    val edited: Boolean = false,
    val saving: Boolean = false
) {
    val hasErrors: Boolean
        get() = listOf(braking, turn, confidence, cooldown).any { it.error != null } ||
            rules.any { it.threshold.error != null }

    val canSave: Boolean get() = edited && !hasErrors && !saving
    val canAddRule: Boolean get() = rules.size < SettingsSanitizer.MAX_RULES

    fun field(field: SettingsField): FieldState = when (field) {
        SettingsField.BRAKING_THRESHOLD -> braking
        SettingsField.TURN_THRESHOLD -> turn
        SettingsField.ANOMALY_CONFIDENCE -> confidence
        SettingsField.ALERT_COOLDOWN -> cooldown
        SettingsField.RULE_THRESHOLD -> error("Rule thresholds belong to a rule")
    }
}

sealed interface SettingsAction {
    data class ChangeField(val field: SettingsField, val text: String) : SettingsAction
    data class ChangeRuleThreshold(val id: Long, val text: String) : SettingsAction
    data class ChangeRuleAxis(val id: Long, val axis: RuleAxis) : SettingsAction
    data class ChangeRuleAction(val id: Long, val action: RuleAction) : SettingsAction
    data class ToggleRule(val id: Long, val enabled: Boolean) : SettingsAction
    data class RemoveRule(val id: Long) : SettingsAction
    data object AddRule : SettingsAction
    data object Save : SettingsAction
    data object Reset : SettingsAction
}

sealed interface SettingsEvent {
    data object Saved : SettingsEvent
    data object ResetDone : SettingsEvent
}
