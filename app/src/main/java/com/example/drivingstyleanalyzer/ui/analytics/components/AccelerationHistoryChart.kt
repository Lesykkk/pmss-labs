package com.example.drivingstyleanalyzer.ui.analytics.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.HistorySample
import com.example.drivingstyleanalyzer.ui.analytics.AccelerationAxis
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.common.data.ExtraStore
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.roundToLong

private val chartStartTime = ExtraStore.Key<Long>()

/** Line chart of one axis over time (Vico). Needs at least two samples. */
@Composable
fun AccelerationHistoryChart(samples: List<HistorySample>, axis: AccelerationAxis, modifier: Modifier = Modifier) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val timeFormatter = remember {
        val formatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
        CartesianValueFormatter { context, offsetMs, _ ->
            val startMs = context.model.extraStore[chartStartTime]
            formatter.format(Instant.ofEpochMilli(startMs + offsetMs.roundToLong()))
        }
    }
    val description = stringResource(R.string.history_chart_description, axis.name)

    LaunchedEffect(samples, axis) {
        val points = samples.asReversed().distinctBy { it.timestampMs }.asReversed()
        val startMs = points.first().timestampMs
        modelProducer.runTransaction {
            lineSeries {
                series(
                    x = points.map { it.timestampMs - startMs },
                    y = points.map { axis.valueOf(it.acceleration) }
                )
            }
            extras { it[chartStartTime] = startMs }
        }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = timeFormatter),
                getXStep = { model ->
                    val seconds = model.width / 1_000
                    ceil(seconds / 5).coerceAtLeast(1.0) * 1_000
                }
            ),
            modelProducer = modelProducer,
            modifier = modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = description },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            animationSpec = null
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AccelerationHistoryChartPreview() {
    DrivingStyleAnalyzerTheme { AccelerationHistoryChart(PreviewSamples.samples, AccelerationAxis.Y) }
}
