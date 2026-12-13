package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun RuleAxisSelector(selected: RuleAxis, onSelect: (RuleAxis) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        RuleAxis.entries.forEachIndexed { index, axis ->
            SegmentedButton(
                selected = axis == selected,
                onClick = { onSelect(axis) },
                shape = SegmentedButtonDefaults.itemShape(index, RuleAxis.entries.size),
                icon = {},
                label = { Text(axisLabel(axis)) }
            )
        }
    }
}

@Composable
fun axisLabel(axis: RuleAxis): String = when (axis) {
    RuleAxis.MAGNITUDE -> stringResource(R.string.rule_axis_magnitude)
    else -> "|${axis.name}|"
}

@Preview(showBackground = true)
@Composable
private fun RuleAxisSelectorPreview() {
    DrivingStyleAnalyzerTheme { RuleAxisSelector(RuleAxis.Z, onSelect = {}) }
}
