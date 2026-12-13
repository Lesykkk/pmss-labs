package com.example.drivingstyleanalyzer.ui.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.repositories.settings.SettingsRepository
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.settings.FieldError
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val errors = ErrorReporter()

    private fun TestScope.repository(): SettingsRepository {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.newFile("s.preferences_pb").also { it.delete() }
        }
        return SettingsRepository(store, errors, backgroundScope)
    }

    private fun SettingsViewModel.type(field: SettingsField, text: String) = onAction(SettingsAction.ChangeField(field, text))

    @Test
    fun loadsStoredValuesAsText() = runTest(main.dispatcher) {
        val viewModel = SettingsViewModel(repository(), errors)
        val state = viewModel.state.value
        assertEquals("3", state.braking.text)
        assertEquals("60", state.confidence.text)
        assertEquals(1, state.rules.size)
        assertFalse(state.canSave) // nothing changed yet
    }

    @Test
    fun invalidInputBlocksSave() = runTest(main.dispatcher) {
        val viewModel = SettingsViewModel(repository(), errors)
        viewModel.type(SettingsField.TURN_THRESHOLD, "3,5a")
        assertEquals(FieldError.NotANumber, viewModel.state.value.turn.error)
        assertTrue(viewModel.state.value.hasErrors)
        assertFalse(viewModel.state.value.canSave)
        viewModel.onAction(SettingsAction.Save) // ignored
        assertTrue(viewModel.state.value.edited)

        viewModel.type(SettingsField.TURN_THRESHOLD, "")
        assertEquals(FieldError.Empty, viewModel.state.value.turn.error)
        viewModel.type(SettingsField.ANOMALY_CONFIDENCE, "120")
        assertEquals(FieldError.OutOfRange(50f, 99f), viewModel.state.value.confidence.error)
        viewModel.type(SettingsField.ALERT_COOLDOWN, "2.5")
        assertEquals(FieldError.NotInteger, viewModel.state.value.cooldown.error)
        viewModel.type(SettingsField.BRAKING_THRESHOLD, "9".repeat(100))
        assertEquals(SettingsForm.MAX_INPUT, viewModel.state.value.braking.text.length)
        assertEquals(FieldError.TooLong, viewModel.state.value.braking.error)
        viewModel.type(SettingsField.RULE_THRESHOLD, "5") // not a top-level field: no change
    }

    @Test
    fun validChangesAreSavedAndApplied() = runTest(main.dispatcher) {
        val repository = repository()
        val viewModel = SettingsViewModel(repository, errors)
        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.type(SettingsField.BRAKING_THRESHOLD, "4,5")
        viewModel.type(SettingsField.TURN_THRESHOLD, "6")
        viewModel.type(SettingsField.ANOMALY_CONFIDENCE, "75")
        viewModel.type(SettingsField.ALERT_COOLDOWN, "10")
        assertTrue(viewModel.state.value.canSave)
        viewModel.onAction(SettingsAction.Save)
        advanceUntilIdle()

        val stored = repository.settings.first { it.brakingThreshold == 4.5f }
        assertEquals(6f, stored.turnThreshold)
        assertEquals(75, stored.anomalyConfidencePercent)
        assertEquals(10, stored.alertCooldownSeconds)
        assertFalse(viewModel.state.value.edited)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.Saved), events)
    }

    @Test
    fun rulesCanBeEditedUpToTheLimit() = runTest(main.dispatcher) {
        val viewModel = SettingsViewModel(repository(), errors)
        repeat(10) { viewModel.onAction(SettingsAction.AddRule) }
        val rules = viewModel.state.value.rules
        assertEquals(5, rules.size)
        assertEquals(rules.map { it.id }.distinct(), rules.map { it.id })
        assertFalse(viewModel.state.value.canAddRule)

        val id = rules.last().id
        viewModel.onAction(SettingsAction.ChangeRuleAxis(id, RuleAxis.MAGNITUDE))
        viewModel.onAction(SettingsAction.ChangeRuleAction(id, RuleAction.FLASHLIGHT))
        viewModel.onAction(SettingsAction.ToggleRule(id, false))
        viewModel.onAction(SettingsAction.ChangeRuleThreshold(id, "0"))
        val rule = viewModel.state.value.rules.last()
        assertEquals(RuleAxis.MAGNITUDE, rule.axis)
        assertEquals(RuleAction.FLASHLIGHT, rule.action)
        assertFalse(rule.enabled)
        assertEquals(FieldError.OutOfRange(1f, 40f), rule.threshold.error)
        assertFalse(viewModel.state.value.canSave)

        viewModel.onAction(SettingsAction.RemoveRule(id))
        assertEquals(4, viewModel.state.value.rules.size)
        assertTrue(viewModel.state.value.canSave)
    }

    @Test
    fun resetRestoresDefaults() = runTest(main.dispatcher) {
        val viewModel = SettingsViewModel(repository(), errors)
        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        viewModel.type(SettingsField.BRAKING_THRESHOLD, "abc")
        viewModel.onAction(SettingsAction.Reset)
        advanceUntilIdle()
        assertEquals("3", viewModel.state.value.braking.text)
        assertNull(viewModel.state.value.braking.error)
        assertFalse(viewModel.state.value.saving)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ResetDone), events)
    }

    @Test
    fun diskErrorOnSaveShowsGenericMessage() = runTest(main.dispatcher) {
        val broken = object : DataStore<Preferences> {
            override val data = flowOf(emptyPreferences())
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw IOException("No space left on device")
        }
        val viewModel = SettingsViewModel(SettingsRepository(broken, errors, backgroundScope), errors)
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { errors.messages.collect { messages += it } }

        viewModel.type(SettingsField.BRAKING_THRESHOLD, "5")
        viewModel.onAction(SettingsAction.Save)
        advanceUntilIdle()
        viewModel.onAction(SettingsAction.Reset)
        advanceUntilIdle()
        assertEquals(listOf(UserMessage.GENERIC, UserMessage.GENERIC), messages)
        assertFalse(viewModel.state.value.saving)
    }
}
