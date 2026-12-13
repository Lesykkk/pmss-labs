package com.example.drivingstyleanalyzer.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.ui.analytics.AnalyticsScreen
import com.example.drivingstyleanalyzer.ui.common.LocalSnackbarHostState
import com.example.drivingstyleanalyzer.ui.common.text
import com.example.drivingstyleanalyzer.ui.dashboard.DashboardScreen
import com.example.drivingstyleanalyzer.ui.main.components.AppBottomBar
import com.example.drivingstyleanalyzer.ui.monitor.MonitorScreen
import com.example.drivingstyleanalyzer.ui.settings.SettingsScreen
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is MainEvent.ShowMessage -> snackbar.showSnackbar(context.getString(event.message.text()))
            }
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbar) {
        MainContent(state.tab, snackbar, onSelect = { viewModel.onAction(MainAction.SelectTab(it)) }) { tab, modifier ->
            val navigate = { target: AppTab -> viewModel.onAction(MainAction.SelectTab(target)) }
            when (tab) {
                AppTab.DASHBOARD -> DashboardScreen(onNavigate = navigate, modifier = modifier)
                AppTab.MONITOR -> MonitorScreen(modifier = modifier)
                AppTab.ANALYTICS -> AnalyticsScreen(modifier = modifier)
                AppTab.SETTINGS -> SettingsScreen(modifier = modifier)
            }
        }
    }
}

@Composable
private fun MainContent(
    tab: AppTab,
    snackbar: SnackbarHostState,
    onSelect: (AppTab) -> Unit,
    content: @Composable (AppTab, Modifier) -> Unit
) {
    BackHandler(enabled = tab != AppTab.DASHBOARD) { onSelect(AppTab.DASHBOARD) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { AppBottomBar(tab, onSelect) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        content(tab, Modifier.padding(padding))
    }
}

@Preview
@Composable
private fun MainContentPreview() {
    DrivingStyleAnalyzerTheme {
        MainContent(AppTab.DASHBOARD, SnackbarHostState(), onSelect = {}) { _, _ -> }
    }
}
