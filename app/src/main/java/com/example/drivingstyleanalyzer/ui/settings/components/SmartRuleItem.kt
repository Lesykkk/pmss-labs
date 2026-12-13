package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.ui.settings.FieldState
import com.example.drivingstyleanalyzer.ui.settings.RuleForm
import com.example.drivingstyleanalyzer.ui.settings.SettingsAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** One "if |axis| > N then action" rule, editable in place. */
@Composable
fun SmartRuleItem(rule: RuleForm, index: Int, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    val summary = stringResource(
        R.string.rule_summary,
        axisLabel(rule.axis),
        rule.threshold.text.ifBlank { "?" },
        stringResource(actionLabel(rule.action))
    )
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.rule_title, index + 1), style = MaterialTheme.typography.titleSmall)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = rule.enabled, onCheckedChange = { onAction(SettingsAction.ToggleRule(rule.id, it)) })
            IconButton(onClick = { onAction(SettingsAction.RemoveRule(rule.id)) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.rule_remove))
            }
        }
        RuleAxisSelector(rule.axis, onSelect = { onAction(SettingsAction.ChangeRuleAxis(rule.id, it)) })
        ThresholdField(
            label = stringResource(R.string.rule_threshold),
            unit = stringResource(R.string.unit_ms2),
            field = SettingsField.RULE_THRESHOLD,
            state = rule.threshold,
            onChange = { onAction(SettingsAction.ChangeRuleThreshold(rule.id, it)) }
        )
        RuleActionSelector(rule.action, onSelect = { onAction(SettingsAction.ChangeRuleAction(rule.id, it)) })
    }
}

@Preview(showBackground = true)
@Composable
private fun SmartRuleItemPreview() {
    DrivingStyleAnalyzerTheme {
        SmartRuleItem(RuleForm(1, RuleAxis.Z, FieldState("10"), RuleAction.VIBRATION_AND_BLE, true), index = 0, onAction = {})
    }
}
