package com.example.drivingstyleanalyzer.repositories.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.store(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.newFile("settings.preferences_pb").also { it.delete() } }

    private suspend fun SettingsRepository.awaitValue(predicate: (DrivingSettings) -> Boolean) = settings.first(predicate)

    @Test
    fun emptyStoreGivesDefaults() = runTest(UnconfinedTestDispatcher()) {
        val repository = SettingsRepository(store(), ErrorReporter(), backgroundScope)
        assertEquals(SettingsRepository.DEFAULTS, repository.settings.value)
    }

    @Test
    fun savedValuesAreReadBack() = runTest(UnconfinedTestDispatcher()) {
        val repository = SettingsRepository(store(), ErrorReporter(), backgroundScope)
        val wanted = DrivingSettings(4.5f, 6f, 80, 15, listOf(SmartRule(3, RuleAxis.MAGNITUDE, 20f)))
        repository.save(wanted)
        assertEquals(wanted, repository.awaitValue { it == wanted })

        repository.reset()
        assertEquals(SettingsRepository.DEFAULTS, repository.awaitValue { it == SettingsRepository.DEFAULTS })
    }

    @Test
    fun invalidStoredValuesAreSanitized() = runTest(UnconfinedTestDispatcher()) {
        val store = store()
        store.edit {
            it[floatPreferencesKey("braking_threshold")] = Float.NaN
            it[floatPreferencesKey("turn_threshold")] = 99f
            it[stringPreferencesKey("smart_rules")] = "1;X;500;VIBRATION;true|broken"
        }
        val repository = SettingsRepository(store, ErrorReporter(), backgroundScope)
        val value = repository.awaitValue { it.turnThreshold == 15f }
        assertEquals(3f, value.brakingThreshold)
        assertEquals(listOf(40f), value.rules.map { it.threshold })
    }

    @Test
    fun unreadableStoreFallsBackToDefaultsAndReports() = runTest(UnconfinedTestDispatcher()) {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk error") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = throw IOException("disk error")
        }
        val errors = ErrorReporter()
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { errors.messages.collect { messages += it } }
        val repository = SettingsRepository(broken, errors, CoroutineScope(backgroundScope.coroutineContext))
        assertEquals(SettingsRepository.DEFAULTS, repository.settings.value)
        assertEquals(listOf(UserMessage.GENERIC), messages)
    }
}
