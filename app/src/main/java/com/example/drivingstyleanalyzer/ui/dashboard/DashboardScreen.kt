package com.example.drivingstyleanalyzer.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.repositories.telemetry.TelemetrySync
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.components.ScreenHeader
import com.example.drivingstyleanalyzer.ui.dashboard.components.AiHeroCard
import com.example.drivingstyleanalyzer.ui.dashboard.components.ConnectionChips
import com.example.drivingstyleanalyzer.ui.dashboard.components.QuickActionsRow
import com.example.drivingstyleanalyzer.ui.dashboard.components.RecentRecordsCard
import com.example.drivingstyleanalyzer.ui.main.AppTab
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun DashboardScreen(
    onNavigate: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DashboardEvent.Navigate -> onNavigate(event.tab)
            }
        }
    }
    DashboardContent(state, viewModel::onAction, modifier)
}

@Composable
fun DashboardContent(state: DashboardState, onAction: (DashboardAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(stringResource(R.string.app_title), stringResource(R.string.tab_dashboard)) {
                FilledTonalIconButton(onClick = { onAction(DashboardAction.OpenSettings) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.tab_settings))
                }
            }
        }
        item { ConnectionChips(state.sync, state.ble) }
        item { AiHeroCard(state.ai, state.bleLinked, state.paused) }
        item { QuickActionsRow(state.flashlightOn, state.paused, onAction) }
        item { RecentRecordsCard(state.recent, onOpenHistory = { onAction(DashboardAction.OpenHistory) }) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8, heightDp = 900)
@Composable
private fun DashboardCalmPreview() {
    DrivingStyleAnalyzerTheme {
        DashboardContent(
            DashboardState(ai = PreviewSamples.ai(), sync = TelemetrySync(connected = true, confirmedCount = 12), recent = PreviewSamples.recent),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8, heightDp = 900)
@Composable
private fun DashboardAnomalyPreview() {
    DrivingStyleAnalyzerTheme {
        DashboardContent(
            DashboardState(
                ai = PreviewSamples.ai(DrivingStyle.ANOMALY),
                ble = ConnectionState.CONNECTED,
                flashlightOn = true,
                recent = PreviewSamples.recent
            ),
            onAction = {}
        )
    }
}
