package com.example.drivingstyleanalyzer.integrations.firebase

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class FirebaseControlClient @Inject constructor(database: FirebaseDatabase) : ControlApi {
    private val ledStatus = database.getReference("control/led_status")

    override val flashlightValues = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.value)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ledStatus.addValueEventListener(listener)
        awaitClose { ledStatus.removeEventListener(listener) }
    }
}
