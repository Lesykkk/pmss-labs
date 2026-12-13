package com.example.drivingstyleanalyzer.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.ActuatorAction
import com.example.drivingstyleanalyzer.models.ActuatorEventSource
import com.example.drivingstyleanalyzer.models.ActuatorResult
import com.example.drivingstyleanalyzer.ui.theme.Amber
import com.example.drivingstyleanalyzer.ui.theme.AmberContainer
import com.example.drivingstyleanalyzer.ui.theme.Blue
import com.example.drivingstyleanalyzer.ui.theme.BlueContainer
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.OrangeContainer
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.RedContainer
import com.example.drivingstyleanalyzer.ui.theme.Teal
import com.example.drivingstyleanalyzer.ui.theme.TealContainer

/** How an actuator event looks in lists: title, icon and colours. */
data class EventLook(@param:StringRes val title: Int, val icon: ImageVector, val container: Color, val content: Color)

fun ActuatorAction.look(): EventLook = when (this) {
    ActuatorAction.BRAKING_ALERT -> EventLook(R.string.event_braking, Icons.Rounded.WarningAmber, OrangeContainer, Orange)
    ActuatorAction.TURN_ALERT -> EventLook(R.string.event_turn, Icons.Rounded.TurnRight, OrangeContainer, Orange)
    ActuatorAction.COMBINED_ALERT -> EventLook(R.string.event_both, Icons.Rounded.WarningAmber, OrangeContainer, Orange)
    ActuatorAction.ANOMALY_ALERT -> EventLook(R.string.event_anomaly, Icons.Rounded.Warning, RedContainer, Red)
    ActuatorAction.RULE_ALERT -> EventLook(R.string.event_rule, Icons.AutoMirrored.Rounded.Rule, RedContainer, Red)
    ActuatorAction.TEST_VIBRATION -> EventLook(R.string.event_test_vibration, Icons.Rounded.Vibration, BlueContainer, Blue)
    ActuatorAction.FLASHLIGHT_ON -> EventLook(R.string.event_flashlight_on, Icons.Rounded.FlashlightOn, AmberContainer, Amber)
    ActuatorAction.FLASHLIGHT_OFF -> EventLook(R.string.event_flashlight_off, Icons.Rounded.FlashlightOff, TealContainer, Teal)
}

/** Placeholder look for a stored sensor sample. */
val SampleLook = EventLook(R.string.record_sample, Icons.Rounded.AutoAwesome, TealContainer, Teal)

@StringRes
fun ActuatorEventSource.label(): Int = when (this) {
    ActuatorEventSource.DRIVING -> R.string.source_driving
    ActuatorEventSource.MANUAL -> R.string.source_manual
    ActuatorEventSource.FIREBASE -> R.string.source_firebase
}

@StringRes
fun ActuatorResult.label(): Int = when (this) {
    ActuatorResult.APPLIED -> R.string.result_applied
    ActuatorResult.SIMULATED -> R.string.result_simulated
    ActuatorResult.FAILED -> R.string.result_failed
}
