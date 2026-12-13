package com.example.drivingstyleanalyzer.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.drivingstyleanalyzer.repositories.settings.SettingsRepository
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Typing into the real text fields: the error appears in place of the hint and "Save" stays disabled. */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show() {
        compose.setContent {
            var state by remember { mutableStateOf(SettingsForm.fromSettings(SettingsRepository.DEFAULTS)) }
            DrivingStyleAnalyzerTheme {
                SettingsContent(state, onAction = { action ->
                    if (action is SettingsAction.ChangeField) {
                        val value = SettingsForm.validate(action.text, action.field)
                        state = when (action.field) {
                            SettingsField.BRAKING_THRESHOLD -> state.copy(braking = value, edited = true)
                            else -> state.copy(turn = value, edited = true)
                        }
                    }
                })
            }
        }
    }

    @Test
    fun letterInNumberShowsErrorAndDisablesSave() {
        show()
        compose.onAllNodesWithText("Різке гальмування").onFirst().performTextReplacement("3,5a")
        compose.onNodeWithText("Введіть число, наприклад 3,5").assertExists()
        compose.onNodeWithTag(SETTINGS_LIST_TAG).performScrollToNode(hasText("Зберегти"))
        compose.onNodeWithText("Зберегти").assertIsNotEnabled()
    }

    @Test
    fun outOfRangeShowsLimits() {
        show()
        compose.onAllNodesWithText("Різке гальмування").onFirst().performTextReplacement("40")
        compose.onNodeWithText("Допустимо від 1 до 15").assertExists()
    }

    @Test
    fun validCommaValueEnablesSave() {
        show()
        compose.onAllNodesWithText("Різке гальмування").onFirst().performTextReplacement("4,5")
        compose.onNodeWithTag(SETTINGS_LIST_TAG).performScrollToNode(hasText("Зберегти"))
        compose.onNodeWithText("Зберегти").assertIsEnabled()
    }
}
