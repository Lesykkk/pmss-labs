package com.example.drivingstyleanalyzer.services.common

import com.example.drivingstyleanalyzer.models.UserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ErrorReporterTest {
    @Test
    fun technicalErrorsReachTheUserAsShortMessages() = runTest(UnconfinedTestDispatcher()) {
        val reporter = ErrorReporter()
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch { reporter.messages.collect { messages += it } }

        reporter.report("Test", "JSON could not be parsed", IllegalArgumentException("Unexpected token"))
        reporter.report("Test", "disk", RuntimeException(), UserMessage.STORAGE_FULL)
        reporter.logOnly("Test", "retry will fix it", RuntimeException())
        reporter.inform(UserMessage.SETTINGS_SAVED)

        assertEquals(listOf(UserMessage.GENERIC, UserMessage.STORAGE_FULL, UserMessage.SETTINGS_SAVED), messages)
    }
}
