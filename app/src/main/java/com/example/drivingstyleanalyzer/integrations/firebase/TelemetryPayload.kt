package com.example.drivingstyleanalyzer.integrations.firebase

/** JSON shape of one record under `sensor_data/<key>` in Firebase. */
data class TelemetryPayload(
    val deviceId: String,
    val type: String,
    val timestamp: Long,
    val x: Float,
    val y: Float,
    val z: Float
) {
    fun toMap(): Map<String, Any> = mapOf(
        "deviceId" to deviceId,
        "sensorType" to "accelerometer",
        "type" to type,
        "timestamp" to timestamp,
        "x" to x,
        "y" to y,
        "z" to z
    )
}
