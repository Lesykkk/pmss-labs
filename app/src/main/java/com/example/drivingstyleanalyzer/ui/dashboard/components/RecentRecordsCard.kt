package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.RecentRecord
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** The last 5 rows of the local database. */
@Composable
fun RecentRecordsCard(records: List<RecentRecord>, onOpenHistory: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.recent_title), Modifier.weight(1f), stringResource(R.string.recent_subtitle))
            TextButton(onClick = onOpenHistory) { Text(stringResource(R.string.recent_all)) }
        }
        if (records.isEmpty()) {
            Text(stringResource(R.string.recent_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        records.forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RecentRecordRow(record)
        }
    }
}

@Preview
@Composable
private fun RecentRecordsCardPreview() {
    DrivingStyleAnalyzerTheme { RecentRecordsCard(PreviewSamples.recent, onOpenHistory = {}) }
}

@Preview
@Composable
private fun RecentRecordsEmptyPreview() {
    DrivingStyleAnalyzerTheme { RecentRecordsCard(emptyList(), onOpenHistory = {}) }
}
