package com.example.drivingstyleanalyzer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Green
import com.example.drivingstyleanalyzer.ui.theme.GreenContainer

/** Pill with a coloured dot: "Firebase · синхронізовано". */
@Composable
fun StatusChip(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(container, CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).background(content, CircleShape))
        Text(text, color = content, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Preview
@Composable
private fun StatusChipPreview() {
    DrivingStyleAnalyzerTheme { StatusChip("Firebase · синхронізовано", GreenContainer, Green) }
}
