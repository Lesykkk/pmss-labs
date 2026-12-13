package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.ui.components.IconBadge
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.OrangeContainer

@Composable
fun CounterTile(label: String, count: Int, icon: ImageVector, container: Color, content: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        IconBadge(icon, container, content, size = 32.dp)
        Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Preview(showBackground = true)
@Composable
private fun CounterTilePreview() {
    DrivingStyleAnalyzerTheme { CounterTile("Гальмування", 3, Icons.Rounded.WarningAmber, OrangeContainer, Orange) }
}
