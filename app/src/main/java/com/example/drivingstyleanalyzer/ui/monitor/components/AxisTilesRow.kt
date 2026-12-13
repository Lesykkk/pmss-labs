package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun AxisTilesRow(acceleration: Acceleration, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AxisTile("X", acceleration.x, Modifier.weight(1f))
        AxisTile("Y", acceleration.y, Modifier.weight(1f))
        AxisTile("Z", acceleration.z, Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun AxisTilesRowPreview() {
    DrivingStyleAnalyzerTheme { AxisTilesRow(Acceleration(0.21f, 9.62f, 0.84f)) }
}
