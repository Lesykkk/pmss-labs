package com.example.drivingstyleanalyzer.integrations.firebase

import kotlinx.coroutines.flow.Flow

/** Cloud endpoint for telemetry. */
interface TelemetryApi {
    /** true while the client is connected to the server. */
    val connected: Flow<Boolean>

    fun write(payload: TelemetryPayload, onComplete: (Result<Unit>) -> Unit)
}
