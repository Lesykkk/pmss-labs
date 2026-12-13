package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Teal

/** One class of the model: label, bar and percentage, drawn on a coloured background. */
@Composable
fun ProbabilityBar(label: String, value: Float, modifier: Modifier = Modifier, color: Color = Color.White) {
    val fraction = value.coerceIn(0f, 1f)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(92.dp))
        Box(Modifier.weight(1f).height(7.dp).background(color.copy(alpha = 0.25f), CircleShape)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(color, CircleShape))
        }
        Text(
            "${(fraction * 100).toInt()}%",
            color = color,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Preview
@Composable
private fun ProbabilityBarPreview() {
    DrivingStyleAnalyzerTheme { Box(Modifier.background(Teal)) { ProbabilityBar("Спокійне", 0.82f) } }
}
