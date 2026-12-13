package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.settings.SettingsAction
import com.example.drivingstyleanalyzer.ui.settings.SettingsState
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Alarm thresholds of the analyzer and the AI. */
@Composable
fun ThresholdsCard(state: SettingsState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    val ms2 = stringResource(R.string.unit_ms2)
    val fields = listOf(
        Triple(SettingsField.BRAKING_THRESHOLD, R.string.settings_braking, ms2),
        Triple(SettingsField.TURN_THRESHOLD, R.string.settings_turn, ms2),
        Triple(SettingsField.ANOMALY_CONFIDENCE, R.string.settings_confidence, stringResource(R.string.unit_percent)),
        Triple(SettingsField.ALERT_COOLDOWN, R.string.settings_cooldown, stringResource(R.string.unit_seconds))
    )
    AppCard(modifier) {
        SectionTitle(stringResource(R.string.settings_thresholds), subtitle = stringResource(R.string.settings_thresholds_subtitle))
        fields.forEach { (field, label, unit) ->
            ThresholdField(
                label = stringResource(label),
                unit = unit,
                field = field,
                state = state.field(field),
                onChange = { onAction(SettingsAction.ChangeField(field, it)) }
            )
        }
    }
}

@Preview
@Composable
private fun ThresholdsCardPreview() {
    DrivingStyleAnalyzerTheme { ThresholdsCard(SettingsState(), onAction = {}) }
}
