package com.example.drivingstyleanalyzer.integrations.firebase

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class FirebaseTelemetryClient @Inject constructor(database: FirebaseDatabase) : TelemetryApi {
    private val connection = database.getReference(".info/connected")
    private val records = database.getReference("sensor_data")

    override val connected = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) == true)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        connection.addValueEventListener(listener)
        awaitClose { connection.removeEventListener(listener) }
    }

    override fun write(payload: TelemetryPayload, onComplete: (Result<Unit>) -> Unit) {
        records.push().setValue(payload.toMap()) { error, _ ->
            onComplete(if (error == null) Result.success(Unit) else Result.failure(error.toException()))
        }
    }
}
