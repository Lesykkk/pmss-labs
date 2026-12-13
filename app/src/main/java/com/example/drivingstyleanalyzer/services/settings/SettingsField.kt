package com.example.drivingstyleanalyzer.services.settings

/** Numeric fields of the settings screen with their allowed range. */
enum class SettingsField(val min: Float, val max: Float, val integer: Boolean) {
    BRAKING_THRESHOLD(1f, 15f, integer = false),
    TURN_THRESHOLD(1f, 15f, integer = false),
    ANOMALY_CONFIDENCE(50f, 99f, integer = true),
    ALERT_COOLDOWN(1f, 60f, integer = true),
    RULE_THRESHOLD(1f, 40f, integer = false)
}
