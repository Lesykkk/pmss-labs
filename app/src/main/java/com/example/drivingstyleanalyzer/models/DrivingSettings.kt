package com.example.drivingstyleanalyzer.models

/** Values the user may change on the settings screen. Limits: services.settings.SettingsLimits. */
data class DrivingSettings(
    val brakingThreshold: Float = 3f,
    val turnThreshold: Float = 3f,
    val anomalyConfidencePercent: Int = 60,
    val alertCooldownSeconds: Int = 3,
    val rules: List<SmartRule> = emptyList()
)
