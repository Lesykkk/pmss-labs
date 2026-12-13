package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun RuleActionSelector(selected: RuleAction, onSelect: (RuleAction) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        RuleAction.entries.forEachIndexed { index, action ->
            SegmentedButton(
                selected = action == selected,
                onClick = { onSelect(action) },
                shape = SegmentedButtonDefaults.itemShape(index, RuleAction.entries.size),
                icon = {},
                label = { Text(stringResource(actionLabel(action)), style = MaterialTheme.typography.labelMedium, maxLines = 1) }
            )
        }
    }
}

@StringRes
fun actionLabel(action: RuleAction): Int = when (action) {
    RuleAction.VIBRATION -> R.string.rule_action_vibration
    RuleAction.FLASHLIGHT -> R.string.rule_action_flashlight
    RuleAction.VIBRATION_AND_BLE -> R.string.rule_action_vibration_ble
}

@Preview(showBackground = true)
@Composable
private fun RuleActionSelectorPreview() {
    DrivingStyleAnalyzerTheme { RuleActionSelector(RuleAction.VIBRATION_AND_BLE, onSelect = {}) }
}
