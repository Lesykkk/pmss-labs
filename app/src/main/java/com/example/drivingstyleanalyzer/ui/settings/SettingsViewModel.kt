package com.example.drivingstyleanalyzer.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivingstyleanalyzer.models.SmartRule
import com.example.drivingstyleanalyzer.repositories.settings.SettingsRepository
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val errors: ErrorReporter
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsForm.fromSettings(repository.settings.value))
    val state = _state.asStateFlow()
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.settings.collect { stored ->
                // Do not throw away what the user is typing when the stored values change.
                if (!_state.value.edited) _state.value = SettingsForm.fromSettings(stored)
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ChangeField -> edit { state ->
                val value = SettingsForm.validate(action.text, action.field)
                when (action.field) {
                    SettingsField.BRAKING_THRESHOLD -> state.copy(braking = value)
                    SettingsField.TURN_THRESHOLD -> state.copy(turn = value)
                    SettingsField.ANOMALY_CONFIDENCE -> state.copy(confidence = value)
                    SettingsField.ALERT_COOLDOWN -> state.copy(cooldown = value)
                    SettingsField.RULE_THRESHOLD -> state
                }
            }
            is SettingsAction.ChangeRuleThreshold -> editRule(action.id) {
                it.copy(threshold = SettingsForm.validate(action.text, SettingsField.RULE_THRESHOLD))
            }
            is SettingsAction.ChangeRuleAxis -> editRule(action.id) { it.copy(axis = action.axis) }
            is SettingsAction.ChangeRuleAction -> editRule(action.id) { it.copy(action = action.action) }
            is SettingsAction.ToggleRule -> editRule(action.id) { it.copy(enabled = action.enabled) }
            is SettingsAction.RemoveRule -> edit { state -> state.copy(rules = state.rules.filterNot { it.id == action.id }) }
            SettingsAction.AddRule -> edit { state ->
                if (!state.canAddRule) return@edit state
                val rule = SmartRule(id = (state.rules.maxOfOrNull { it.id } ?: 0L) + 1)
                state.copy(rules = state.rules + SettingsForm.ruleForm(rule))
            }
            SettingsAction.Save -> save()
            SettingsAction.Reset -> reset()
        }
    }

    private fun edit(transform: (SettingsState) -> SettingsState) {
        _state.update { transform(it).copy(edited = true) }
    }

    private fun editRule(id: Long, transform: (RuleForm) -> RuleForm) = edit { state ->
        state.copy(rules = state.rules.map { if (it.id == id) transform(it) else it })
    }

    private fun save() {
        val current = _state.value
        if (!current.canSave) return
        val settings = SettingsForm.toSettings(current) ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                repository.save(settings)
                _state.update { it.copy(edited = false) }
                _events.send(SettingsEvent.Saved)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errors.report(TAG, "Could not save settings", error)
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }
    }

    private fun reset() {
        _state.value = SettingsForm.fromSettings(SettingsRepository.DEFAULTS).copy(saving = true)
        viewModelScope.launch {
            try {
                repository.reset()
                _events.send(SettingsEvent.ResetDone)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errors.report(TAG, "Could not reset settings", error)
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
