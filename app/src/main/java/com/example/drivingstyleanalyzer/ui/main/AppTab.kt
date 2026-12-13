package com.example.drivingstyleanalyzer.ui.main

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.drivingstyleanalyzer.R

enum class AppTab(@param:StringRes val label: Int, val icon: ImageVector) {
    DASHBOARD(R.string.tab_dashboard, Icons.Rounded.SpaceDashboard),
    MONITOR(R.string.tab_monitor, Icons.Rounded.Speed),
    ANALYTICS(R.string.tab_analytics, Icons.Rounded.Insights),
    SETTINGS(R.string.tab_settings, Icons.Rounded.Tune)
}
