package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ml.DrivingStyleClassifier
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.services.ai.AiState
import com.example.drivingstyleanalyzer.services.ai.AiStatus

@Composable
fun AiInsightsCard(state: AiState) {
    val insight = state.insight
    val colors = MaterialTheme.colorScheme
    val warning = state.status == AiStatus.ERROR ||
        (state.status == AiStatus.ACTIVE && insight != null && insight.style != DrivingStyle.CALM)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (warning) colors.tertiaryContainer else colors.secondaryContainer,
            contentColor = if (warning) colors.onTertiaryContainer else colors.onSecondaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ai_title), style = MaterialTheme.typography.labelLarge)

            when {
                state.status == AiStatus.ERROR ->
                    Text(stringResource(R.string.ai_error), color = colors.error)
                insight == null -> {
                    val message = when (state.status) {
                        AiStatus.COLLECTING -> stringResource(
                            R.string.ai_collecting, state.windowFill, DrivingStyleClassifier.WINDOW_SIZE
                        )
                        else -> stringResource(R.string.ai_idle)
                    }
                    Text(message, style = MaterialTheme.typography.titleMedium)
                }
                else -> {
                    Text(
                        stringResource(
                            R.string.ai_current,
                            stringResource(styleLabel(insight.style)),
                            insight.confidence * 100f
                        ),
                        style = MaterialTheme.typography.titleLarge
                    )
                    DrivingStyle.entries.forEach { style ->
                        ProbabilityRow(stringResource(styleLabel(style)), insight.probabilities[style.ordinal])
                    }
                    if (state.status == AiStatus.PAUSED) Text(stringResource(R.string.ai_paused))
                    Text(
                        stringResource(
                            if (state.highRateRecording) R.string.ai_recording_fast else R.string.ai_recording_normal
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(R.string.ai_stats, state.inferenceCount, insight.inferenceUs / 1000f, state.anomalyCount),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ProbabilityRow(label: String, probability: Float) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.width(96.dp), style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(
            progress = { probability.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        Text("%3.0f%%".format(probability * 100f), Modifier.width(44.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun styleLabel(style: DrivingStyle) = when (style) {
    DrivingStyle.CALM -> R.string.ai_style_calm
    DrivingStyle.AGGRESSIVE -> R.string.ai_style_aggressive
    DrivingStyle.ANOMALY -> R.string.ai_style_anomaly
}
