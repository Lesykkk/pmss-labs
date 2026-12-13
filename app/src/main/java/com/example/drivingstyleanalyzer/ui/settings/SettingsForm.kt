package com.example.drivingstyleanalyzer.ui.settings

import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.services.settings.InputParser
import com.example.drivingstyleanalyzer.services.settings.ParseResult
import com.example.drivingstyleanalyzer.services.settings.SettingsField

/** Pure conversions between the stored settings and the text form (unit-tested). */
object SettingsForm {
    /** Hard cap on what we keep from the keyboard; longer input is cut, then reported as too long. */
    const val MAX_INPUT = 12

    fun validate(text: String, field: SettingsField): FieldState {
        val clipped = text.take(MAX_INPUT)
        val error = (InputParser.parse(clipped, field) as? ParseResult.Invalid)?.error
        return FieldState(clipped, error)
    }

    fun fromSettings(settings: DrivingSettings): SettingsState = SettingsState(
        braking = FieldState(InputParser.format(settings.brakingThreshold)),
        turn = FieldState(InputParser.format(settings.turnThreshold)),
        confidence = FieldState(settings.anomalyConfidencePercent.toString()),
        cooldown = FieldState(settings.alertCooldownSeconds.toString()),
        rules = settings.rules.map(::ruleForm)
    )

    fun ruleForm(rule: SmartRule): RuleForm =
        RuleForm(rule.id, rule.axis, FieldState(InputParser.format(rule.threshold)), rule.action, rule.enabled)

    /** null while any field is invalid, so nothing broken can ever be saved. */
    fun toSettings(state: SettingsState): DrivingSettings? {
        val braking = value(state.braking, SettingsField.BRAKING_THRESHOLD) ?: return null
        val turn = value(state.turn, SettingsField.TURN_THRESHOLD) ?: return null
        val confidence = value(state.confidence, SettingsField.ANOMALY_CONFIDENCE) ?: return null
        val cooldown = value(state.cooldown, SettingsField.ALERT_COOLDOWN) ?: return null
        val rules = state.rules.map { form ->
            val threshold = value(form.threshold, SettingsField.RULE_THRESHOLD) ?: return null
            SmartRule(form.id, form.axis, threshold, form.action, form.enabled)
        }
        return DrivingSettings(braking, turn, confidence.toInt(), cooldown.toInt(), rules)
    }

    private fun value(field: FieldState, kind: SettingsField): Float? =
        (InputParser.parse(field.text, kind) as? ParseResult.Valid)?.value
}
