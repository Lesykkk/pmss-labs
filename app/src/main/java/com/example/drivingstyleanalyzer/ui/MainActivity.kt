package com.example.drivingstyleanalyzer.ui

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.analytics.AnalyticsScreen
import com.example.drivingstyleanalyzer.ui.analytics.SensorViewModel
import com.example.drivingstyleanalyzer.ui.monitor.MonitorAction
import com.example.drivingstyleanalyzer.ui.monitor.MonitorScreen
import com.example.drivingstyleanalyzer.ui.monitor.MonitorViewModel
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

class MainActivity : ComponentActivity() {
    private val vm: MonitorViewModel by viewModels()
    private val sensorViewModel: SensorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DrivingStyleAnalyzerTheme {
                MainScreen(vm, sensorViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onAction(MonitorAction.Start)
    }

    override fun onPause() {
        vm.onAction(MonitorAction.Stop)
        super.onPause()
    }
}

private enum class MainTab(val label: Int) {
    MONITOR(R.string.tab_monitor),
    ANALYTICS(R.string.tab_analytics)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(monitorViewModel: MonitorViewModel, sensorViewModel: SensorViewModel) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.MONITOR) }
    BackHandler(enabled = selectedTab == MainTab.ANALYTICS) { selectedTab = MainTab.MONITOR }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(title = { Text(stringResource(R.string.app_name)) })
                PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                    MainTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { Text(stringResource(tab.label)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (selectedTab) {
            MainTab.MONITOR -> MonitorScreen(monitorViewModel, modifier)
            MainTab.ANALYTICS -> AnalyticsScreen(sensorViewModel, modifier)
        }
    }
}
