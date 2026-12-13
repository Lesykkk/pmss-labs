package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.services.settings.SettingsSanitizer
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.settings.FieldState
import com.example.drivingstyleanalyzer.ui.settings.RuleForm
import com.example.drivingstyleanalyzer.ui.settings.SettingsAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun SmartRulesCard(rules: List<RuleForm>, canAddRule: Boolean, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        SectionTitle(stringResource(R.string.rules_title), subtitle = stringResource(R.string.rules_subtitle))
        if (rules.isEmpty()) {
            Text(stringResource(R.string.rules_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        rules.forEachIndexed { index, rule -> SmartRuleItem(rule, index, onAction) }
        OutlinedButton(onClick = { onAction(SettingsAction.AddRule) }, enabled = canAddRule, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(
                if (canAddRule) stringResource(R.string.rules_add) else stringResource(R.string.rules_limit, SettingsSanitizer.MAX_RULES)
            )
        }
    }
}

@Preview
@Composable
private fun SmartRulesCardPreview() {
    DrivingStyleAnalyzerTheme {
        SmartRulesCard(listOf(RuleForm(1, RuleAxis.X, FieldState("10"), RuleAction.VIBRATION, true)), canAddRule = true, onAction = {})
    }
}

@Preview
@Composable
private fun SmartRulesCardEmptyPreview() {
    DrivingStyleAnalyzerTheme { SmartRulesCard(emptyList(), canAddRule = true, onAction = {}) }
}
