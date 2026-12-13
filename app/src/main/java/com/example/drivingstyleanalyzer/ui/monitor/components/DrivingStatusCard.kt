package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.services.settings.InputParser
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.components.IconBadge
import com.example.drivingstyleanalyzer.ui.monitor.StatusKind
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.ui.theme.Orange
import com.example.drivingstyleanalyzer.ui.theme.OrangeContainer
import com.example.drivingstyleanalyzer.ui.theme.Teal
import com.example.drivingstyleanalyzer.ui.theme.TealContainer

/** Result of the threshold analyzer (braking / turn) with the thresholds it uses. */
@Composable
fun DrivingStatusCard(
    kind: StatusKind,
    isWarning: Boolean,
    brakingThreshold: Float,
    turnThreshold: Float,
    modifier: Modifier = Modifier
) {
    @StringRes val message = when (kind) {
        StatusKind.WAITING -> R.string.status_waiting
        StatusKind.PAUSED -> R.string.status_paused
        StatusKind.MISSING -> R.string.status_missing
        StatusKind.ERROR -> R.string.status_error
        StatusKind.SMOOTH -> R.string.status_smooth
        StatusKind.BRAKING -> R.string.status_braking
        StatusKind.TURN -> R.string.status_turn
        StatusKind.BOTH -> R.string.status_both
    }
    val container = if (isWarning) OrangeContainer else TealContainer
    val content = if (isWarning) Orange else Teal

    AppCard(modifier, containerColor = container, contentColor = content, border = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBadge(if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle, content, container, size = 44.dp)
            Column {
                Text(stringResource(R.string.current_status).uppercase(), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(message), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.status_thresholds, InputParser.format(brakingThreshold), InputParser.format(turnThreshold)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Preview
@Composable
private fun DrivingStatusSmoothPreview() {
    DrivingStyleAnalyzerTheme { DrivingStatusCard(StatusKind.SMOOTH, false, 3f, 3.5f) }
}

@Preview
@Composable
private fun DrivingStatusBrakingPreview() {
    DrivingStyleAnalyzerTheme { DrivingStatusCard(StatusKind.BRAKING, true, 3f, 3.5f) }
}
