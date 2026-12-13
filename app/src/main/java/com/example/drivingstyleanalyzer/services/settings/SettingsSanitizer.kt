package com.example.drivingstyleanalyzer.services.settings

import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.SmartRule

/**
 * Last line of defence: whatever is stored (old app version, corrupted file),
 * the services only ever see values inside the allowed ranges.
 */
object SettingsSanitizer {
    const val MAX_RULES = 5

    fun sanitize(settings: DrivingSettings): DrivingSettings {
        val defaults = DrivingSettings()
        return DrivingSettings(
            brakingThreshold = clamp(settings.brakingThreshold, SettingsField.BRAKING_THRESHOLD, defaults.brakingThreshold),
            turnThreshold = clamp(settings.turnThreshold, SettingsField.TURN_THRESHOLD, defaults.turnThreshold),
            anomalyConfidencePercent = clamp(
                settings.anomalyConfidencePercent.toFloat(), SettingsField.ANOMALY_CONFIDENCE,
                defaults.anomalyConfidencePercent.toFloat()
            ).toInt(),
            alertCooldownSeconds = clamp(
                settings.alertCooldownSeconds.toFloat(), SettingsField.ALERT_COOLDOWN,
                defaults.alertCooldownSeconds.toFloat()
            ).toInt(),
            rules = settings.rules.distinctBy { it.id }.take(MAX_RULES).map(::sanitize)
        )
    }

    private fun sanitize(rule: SmartRule) =
        rule.copy(threshold = clamp(rule.threshold, SettingsField.RULE_THRESHOLD, SmartRule(0).threshold))

    private fun clamp(value: Float, field: SettingsField, fallback: Float): Float =
        if (value.isFinite()) value.coerceIn(field.min, field.max) else fallback
}
