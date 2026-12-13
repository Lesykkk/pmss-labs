package com.example.drivingstyleanalyzer.repositories.control

import com.example.drivingstyleanalyzer.integrations.firebase.ControlApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Turns raw values of `control/led_status` into commands; anything unexpected is [FlashlightCommand.Invalid]. */
@Singleton
class ControlRepository @Inject constructor(api: ControlApi) {
    val commands = api.flashlightValues.map { value ->
        when (value) {
            null -> FlashlightCommand.Missing
            true, "on" -> FlashlightCommand.Set(true)
            false, "off" -> FlashlightCommand.Set(false)
            else -> FlashlightCommand.Invalid
        }
    }.distinctUntilChanged()
}
