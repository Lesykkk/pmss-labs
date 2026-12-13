package com.example.drivingstyleanalyzer.ui.analytics

import android.database.sqlite.SQLiteFullException
import com.example.drivingstyleanalyzer.models.Acceleration
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.repositories.history.HistoryRepository
import com.example.drivingstyleanalyzer.services.common.ErrorReporter
import com.example.drivingstyleanalyzer.testutil.FakeSensorDao
import com.example.drivingstyleanalyzer.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()
    private val dao = FakeSensorDao()

    @Test
    fun showsHistoryAndSwitchesAxis() = runTest(main.dispatcher) {
        val history = HistoryRepository(dao, ErrorReporter(), backgroundScope)
        val viewModel = AnalyticsViewModel(history, ErrorReporter())
        history.recordSample(HistorySample(1L, Acceleration(1f, 2f, 3f)), null)

        val content = viewModel.state.value.content as HistoryContent.Ready
        assertEquals(1, content.samples.size)
        assertEquals(AccelerationAxis.Y, viewModel.state.value.axis)
        viewModel.onAction(AnalyticsAction.SelectAxis(AccelerationAxis.Z))
        assertEquals(AccelerationAxis.Z, viewModel.state.value.axis)
        assertEquals(3f, AccelerationAxis.Z.valueOf(content.samples.first().acceleration))
        assertEquals(1f, AccelerationAxis.X.valueOf(content.samples.first().acceleration))
    }

    @Test
    fun readErrorAndRetry() = runTest(main.dispatcher) {
        dao.readFailure = IllegalStateException("cannot open database")
        val viewModel = AnalyticsViewModel(HistoryRepository(dao, ErrorReporter(), backgroundScope), ErrorReporter())
        assertEquals(HistoryContent.Error, viewModel.state.value.content)

        dao.readFailure = null
        viewModel.onAction(AnalyticsAction.Retry)
        assertTrue(viewModel.state.value.content is HistoryContent.Ready)
    }

    @Test
    fun writeFailureIsShown() = runTest(main.dispatcher) {
        val history = HistoryRepository(dao, ErrorReporter(), backgroundScope)
        val viewModel = AnalyticsViewModel(history, ErrorReporter())
        dao.failure = SQLiteFullException("full")
        history.recordSample(HistorySample(1L, Acceleration()), null)
        assertTrue(viewModel.state.value.writeFailed)
    }
}
