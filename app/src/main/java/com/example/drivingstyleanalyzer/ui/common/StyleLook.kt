package com.example.drivingstyleanalyzer.ui.common

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.Teal

/** Colour and texts of the AI hero card for each class of the model. */
data class StyleLook(
    @param:StringRes val label: Int,
    @param:StringRes val hint: Int,
    val color: Color
)

fun DrivingStyle?.look(): StyleLook = when (this) {
    DrivingStyle.AGGRESSIVE -> StyleLook(R.string.style_aggressive, R.string.style_aggressive_hint, Orange)
    DrivingStyle.ANOMALY -> StyleLook(R.string.style_anomaly, R.string.style_anomaly_hint, Red)
    DrivingStyle.CALM -> StyleLook(R.string.style_calm, R.string.style_calm_hint, Teal)
    null -> StyleLook(R.string.style_unknown, R.string.style_unknown_hint, Teal)
}
