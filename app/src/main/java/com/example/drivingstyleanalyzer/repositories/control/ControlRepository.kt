package com.example.drivingstyleanalyzer.repositories.control

import com.example.drivingstyleanalyzer.integrations.firebase.FirebaseControlClient
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

sealed interface FlashlightCommand {
    data object Missing : FlashlightCommand
    data object Invalid : FlashlightCommand
    data class Set(val enabled: Boolean) : FlashlightCommand
}

class ControlRepository(client: FirebaseControlClient) {
    val commands = client.flashlightValues.map { value ->
        when (value) {
            null -> FlashlightCommand.Missing
            true, "on" -> FlashlightCommand.Set(true)
            false, "off" -> FlashlightCommand.Set(false)
            else -> FlashlightCommand.Invalid
        }
    }.distinctUntilChanged()
}
