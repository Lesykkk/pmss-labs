package com.example.drivingstyleanalyzer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Card title with an optional grey subtitle. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SectionTitlePreview() {
    DrivingStyleAnalyzerTheme { SectionTitle("Пороги тривоги", subtitle = "Значення в м/с²") }
}
