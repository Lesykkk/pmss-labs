package com.example.drivingstyleanalyzer.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.repositories.settings.SettingsRepository
import com.example.drivingstyleanalyzer.services.settings.FieldError
import com.example.drivingstyleanalyzer.ui.common.LocalSnackbarHostState
import com.example.drivingstyleanalyzer.ui.components.ScreenHeader
import com.example.drivingstyleanalyzer.ui.settings.components.SettingsActionsBar
import com.example.drivingstyleanalyzer.ui.settings.components.SmartRulesCard
import com.example.drivingstyleanalyzer.ui.settings.components.ThresholdsCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

const val SETTINGS_LIST_TAG = "settings_list"

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHostState.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val text = when (event) {
                SettingsEvent.Saved -> R.string.settings_saved
                SettingsEvent.ResetDone -> R.string.settings_reset_done
            }
            snackbar.showSnackbar(context.getString(text))
        }
    }

    SettingsContent(state, viewModel::onAction, modifier)
}

@Composable
fun SettingsContent(state: SettingsState, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(SETTINGS_LIST_TAG),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(stringResource(R.string.app_title), stringResource(R.string.settings_title)) }
        item { ThresholdsCard(state, onAction) }
        item { SmartRulesCard(state.rules, state.canAddRule, onAction) }
        item { SettingsActionsBar(canSave = state.canSave, saving = state.saving, onAction = onAction) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F5F8, heightDp = 1500)
@Composable
private fun SettingsPreview() {
    val form = SettingsForm.fromSettings(SettingsRepository.DEFAULTS)
    DrivingStyleAnalyzerTheme {
        SettingsContent(form.copy(turn = FieldState("3,5a", FieldError.NotANumber), edited = true), onAction = {})
    }
}
