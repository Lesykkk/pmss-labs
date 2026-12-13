package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.services.monitoring.DrivingAnalysis
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.Blue
import com.example.drivingstyleanalyzer.ui.theme.BlueContainer
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.OrangeContainer
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.RedContainer

@Composable
fun EventCountersCard(analysis: DrivingAnalysis, onReset: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.event_counters), Modifier.weight(1f))
            TextButton(onClick = onReset) { Text(stringResource(R.string.reset_counts)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CounterTile(
                stringResource(R.string.braking_label), analysis.brakingCount,
                Icons.Rounded.WarningAmber, OrangeContainer, Orange, Modifier.weight(1f)
            )
            CounterTile(
                stringResource(R.string.turn_label), analysis.turnCount,
                Icons.Rounded.TurnRight, BlueContainer, Blue, Modifier.weight(1f)
            )
            CounterTile(
                stringResource(R.string.anomaly_label), analysis.anomalyCount,
                Icons.Rounded.Warning, RedContainer, Red, Modifier.weight(1f)
            )
        }
    }
}

@Preview
@Composable
private fun EventCountersCardPreview() {
    DrivingStyleAnalyzerTheme {
        EventCountersCard(DrivingAnalysis(brakingCount = 3, turnCount = 5, anomalyCount = 1), onReset = {})
    }
}
