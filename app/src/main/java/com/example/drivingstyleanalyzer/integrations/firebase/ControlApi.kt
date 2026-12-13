package com.example.drivingstyleanalyzer.integrations.firebase

import kotlinx.coroutines.flow.Flow

/** Remote commands for the actuators, as raw values from the cloud. */
interface ControlApi {
    val flashlightValues: Flow<Any?>
}
