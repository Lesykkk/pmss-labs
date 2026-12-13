package com.example.drivingstyleanalyzer.services.common

import android.util.Log
import com.example.drivingstyleanalyzer.models.UserMessage
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One place for failures: the original error always goes to LogCat with its stack trace,
 * while the user only sees a short, friendly [UserMessage] in a snackbar.
 */
@Singleton
class ErrorReporter @Inject constructor() {
    private val _messages = MutableSharedFlow<UserMessage>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val messages: SharedFlow<UserMessage> = _messages.asSharedFlow()

    fun report(tag: String, message: String, error: Throwable, userMessage: UserMessage = UserMessage.GENERIC) {
        Log.e(tag, message, error)
        _messages.tryEmit(userMessage)
    }

    /** Logs a problem the user does not need to hear about (e.g. a retry will fix it). */
    fun logOnly(tag: String, message: String, error: Throwable) {
        Log.e(tag, message, error)
    }

    fun inform(message: UserMessage) {
        _messages.tryEmit(message)
    }
}
