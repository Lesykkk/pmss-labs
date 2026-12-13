package com.example.drivingstyleanalyzer.models

/** "If [axis] > [threshold] m/s², then [action]" — configured by the user. */
data class SmartRule(
    val id: Long,
    val axis: RuleAxis = RuleAxis.Z,
    val threshold: Float = 10f,
    val action: RuleAction = RuleAction.VIBRATION,
    val enabled: Boolean = true
)
