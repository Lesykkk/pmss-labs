package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.settings.SettingsAction
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Reset to defaults / Save. Save is disabled while the form has errors or nothing changed. */
@Composable
fun SettingsActionsBar(canSave: Boolean, saving: Boolean, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { onAction(SettingsAction.Reset) }, enabled = !saving, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_reset))
        }
        Button(onClick = { onAction(SettingsAction.Save) }, enabled = canSave, modifier = Modifier.weight(1f)) {
            if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.settings_save))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsActionsBarPreview() {
    DrivingStyleAnalyzerTheme { SettingsActionsBar(canSave = false, saving = false, onAction = {}) }
}
