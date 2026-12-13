package com.example.drivingstyleanalyzer.ui.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.analytics.components.AccelerationCard
import com.example.drivingstyleanalyzer.ui.analytics.components.HistoryErrorCard
import com.example.drivingstyleanalyzer.ui.analytics.components.HistoryEventRow
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.components.ScreenHeader
import com.example.drivingstyleanalyzer.ui.components.SectionTitle
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun AnalyticsScreen(modifier: Modifier = Modifier, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AnalyticsContent(state, viewModel::onAction, modifier)
}

@Composable
fun AnalyticsContent(state: AnalyticsState, onAction: (AnalyticsAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(stringResource(R.string.app_title), stringResource(R.string.tab_analytics)) }
        if (state.writeFailed) {
            item { Text(stringResource(R.string.history_write_error), color = MaterialTheme.colorScheme.error) }
        }
        when (val content = state.content) {
            HistoryContent.Loading -> item { CircularProgressIndicator() }
            HistoryContent.Error -> item { HistoryErrorCard(onRetry = { onAction(AnalyticsAction.Retry) }) }
            is HistoryContent.Ready -> {
                item {
                    AccelerationCard(content.samples, state.axis, onSelectAxis = { onAction(AnalyticsAction.SelectAxis(it)) })
                }
                item { SectionTitle(stringResource(R.string.history_events), subtitle = stringResource(R.string.history_events_subtitle)) }
                if (content.events.isEmpty()) {
                    item { Text(stringResource(R.string.history_no_events), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(content.events, key = { it.id }) { HistoryEventRow(it.event) }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8, heightDp = 900)
@Composable
private fun AnalyticsPreview() {
    DrivingStyleAnalyzerTheme {
        AnalyticsContent(AnalyticsState(HistoryContent.Ready(PreviewSamples.samples, PreviewSamples.events)), onAction = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8)
@Composable
private fun AnalyticsErrorPreview() {
    DrivingStyleAnalyzerTheme { AnalyticsContent(AnalyticsState(HistoryContent.Error, writeFailed = true), onAction = {}) }
}
