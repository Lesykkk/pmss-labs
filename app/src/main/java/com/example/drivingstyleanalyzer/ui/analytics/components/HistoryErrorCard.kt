package com.example.drivingstyleanalyzer.ui.analytics.components

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.RedContainer

/** The history could not be read: a short message and a retry button (details are in LogCat). */
@Composable
fun HistoryErrorCard(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier, containerColor = RedContainer, contentColor = Red, border = false) {
        Text(stringResource(R.string.error_generic))
        Button(onClick = onRetry) { Text(stringResource(R.string.history_retry)) }
    }
}

@Preview
@Composable
private fun HistoryErrorCardPreview() {
    DrivingStyleAnalyzerTheme { HistoryErrorCard(onRetry = {}) }
}
