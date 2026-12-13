package com.example.drivingstyleanalyzer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.OrangeContainer

/** Icon in a tinted circle (history rows, counters). */
@Composable
fun IconBadge(icon: ImageVector, container: Color, content: Color, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Box(modifier.size(size).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

@Preview
@Composable
private fun IconBadgePreview() {
    DrivingStyleAnalyzerTheme { IconBadge(Icons.Rounded.Vibration, OrangeContainer, Orange) }
}
