package com.example.drivingstyleanalyzer.repositories.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.drivingstyleanalyzer.di.ApplicationScope
import com.example.drivingstyleanalyzer.models.DrivingSettings
import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.settings.SettingsSanitizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** Persists the user's thresholds and smart rules in DataStore. */
@Singleton
class SettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
    private val errors: ErrorReporter,
    @ApplicationScope scope: CoroutineScope
) : SettingsProvider {
    override val settings: StateFlow<DrivingSettings> = store.data
        .map(::read)
        .catch { error ->
            errors.report(TAG, "Could not read settings, using defaults", error)
            emit(DEFAULTS)
        }
        .stateIn(scope, SharingStarted.Eagerly, DEFAULTS)

    /** Saves already validated values; throws if the disk write fails (the caller reports it). */
    suspend fun save(settings: DrivingSettings) {
        val clean = SettingsSanitizer.sanitize(settings)
        store.edit { preferences ->
            preferences[BRAKING] = clean.brakingThreshold
            preferences[TURN] = clean.turnThreshold
            preferences[CONFIDENCE] = clean.anomalyConfidencePercent
            preferences[COOLDOWN] = clean.alertCooldownSeconds
            preferences[RULES] = RuleCodec.encode(clean.rules)
        }
    }

    suspend fun reset() = save(DEFAULTS)

    private fun read(preferences: Preferences): DrivingSettings = SettingsSanitizer.sanitize(
        DrivingSettings(
            brakingThreshold = preferences[BRAKING] ?: DEFAULTS.brakingThreshold,
            turnThreshold = preferences[TURN] ?: DEFAULTS.turnThreshold,
            anomalyConfidencePercent = preferences[CONFIDENCE] ?: DEFAULTS.anomalyConfidencePercent,
            alertCooldownSeconds = preferences[COOLDOWN] ?: DEFAULTS.alertCooldownSeconds,
            rules = preferences[RULES]?.let(RuleCodec::decode) ?: DEFAULTS.rules
        )
    )

    companion object {
        private const val TAG = "SettingsRepository"
        private val BRAKING = floatPreferencesKey("braking_threshold")
        private val TURN = floatPreferencesKey("turn_threshold")
        private val CONFIDENCE = intPreferencesKey("anomaly_confidence")
        private val COOLDOWN = intPreferencesKey("alert_cooldown")
        private val RULES = stringPreferencesKey("smart_rules")

        /** Methodichka example: "if X > 10 then vibrate" (and tell the BLE hub). */
        val DEFAULTS = DrivingSettings(
            rules = listOf(SmartRule(id = 1, axis = RuleAxis.X, threshold = 10f, action = RuleAction.VIBRATION_AND_BLE))
        )
    }
}
