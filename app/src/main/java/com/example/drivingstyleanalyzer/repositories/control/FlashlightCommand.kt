package com.example.drivingstyleanalyzer.repositories.control

sealed interface FlashlightCommand {
    data object Missing : FlashlightCommand
    data object Invalid : FlashlightCommand
    data class Set(val enabled: Boolean) : FlashlightCommand
}
