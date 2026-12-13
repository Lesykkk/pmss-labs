package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.dashboard.DashboardAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Torch, test vibration and pause of monitoring. */
@Composable
fun QuickActionsRow(flashlightOn: Boolean, paused: Boolean, onAction: (DashboardAction) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickActionButton(
            icon = if (flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            label = stringResource(R.string.quick_flashlight),
            active = flashlightOn,
            onClick = { onAction(DashboardAction.ToggleFlashlight) },
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            icon = Icons.Rounded.Vibration,
            label = stringResource(R.string.quick_vibration),
            active = false,
            onClick = { onAction(DashboardAction.Vibrate) },
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            label = stringResource(if (paused) R.string.quick_resume else R.string.quick_pause),
            active = paused,
            onClick = { onAction(DashboardAction.TogglePause) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickActionsRowPreview() {
    DrivingStyleAnalyzerTheme { QuickActionsRow(flashlightOn = true, paused = false, onAction = {}) }
}
