package com.example.drivingstyleanalyzer.models

/** What a smart rule does when it fires. */
enum class RuleAction {
    VIBRATION,
    FLASHLIGHT,
    VIBRATION_AND_BLE;

    val vibrates: Boolean get() = this != FLASHLIGHT
    val sendsBle: Boolean get() = this == VIBRATION_AND_BLE
}
