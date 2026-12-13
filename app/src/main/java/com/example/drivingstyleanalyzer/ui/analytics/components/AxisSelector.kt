package com.example.drivingstyleanalyzer.ui.analytics.components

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
import com.example.drivingstyleanalyzer.ui.analytics.AccelerationAxis
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun AxisSelector(selected: AccelerationAxis, onSelect: (AccelerationAxis) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        AccelerationAxis.entries.forEachIndexed { index, axis ->
            SegmentedButton(
                selected = axis == selected,
                onClick = { onSelect(axis) },
                shape = SegmentedButtonDefaults.itemShape(index, AccelerationAxis.entries.size),
                label = { Text(stringResource(R.string.history_axis, axis.name)) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AxisSelectorPreview() {
    DrivingStyleAnalyzerTheme { AxisSelector(AccelerationAxis.Y, onSelect = {}) }
}
