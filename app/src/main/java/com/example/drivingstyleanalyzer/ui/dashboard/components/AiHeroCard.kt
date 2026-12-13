package com.example.drivingstyleanalyzer.ui.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ml.DrivingStyleClassifier
import com.example.drivingstyleanalyzer.models.DrivingStyle
import com.example.drivingstyleanalyzer.services.ai.AiState
import com.example.drivingstyleanalyzer.services.ai.AiStatus
import com.example.drivingstyleanalyzer.ui.common.PreviewSamples
import com.example.drivingstyleanalyzer.ui.common.look
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Big coloured card with the model's verdict: teal = calm, orange = aggressive, red = anomaly. */
@Composable
fun AiHeroCard(ai: AiState, bleLinked: Boolean, paused: Boolean, modifier: Modifier = Modifier) {
    val insight = ai.insight
    val look = insight?.style.look()
    val background by animateColorAsState(look.color, label = "hero")
    val onHero = Color.White

    AppCard(modifier, containerColor = background, contentColor = onHero, border = false) {
        Text(stringResource(R.string.ai_label).uppercase(), style = MaterialTheme.typography.labelSmall, color = onHero.copy(alpha = 0.8f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(stringResource(look.label), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (insight != null) {
                Text("${(insight.confidence * 100).toInt()}%", style = MaterialTheme.typography.displaySmall)
            }
        }
        if (insight != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DrivingStyle.entries.forEach { style ->
                    ProbabilityBar(stringResource(style.look().label), insight.probabilities.getOrElse(style.ordinal) { 0f })
                }
            }
        }
        Text(hint(ai, bleLinked, paused), style = MaterialTheme.typography.bodySmall, color = onHero.copy(alpha = 0.9f))
    }
}

@Composable
private fun hint(ai: AiState, bleLinked: Boolean, paused: Boolean): String = when {
    paused -> stringResource(R.string.ai_paused)
    ai.status == AiStatus.ERROR -> stringResource(R.string.ai_error)
    ai.status == AiStatus.COLLECTING -> stringResource(R.string.ai_collecting, ai.windowFill, DrivingStyleClassifier.WINDOW_SIZE)
    ai.insight?.style == DrivingStyle.ANOMALY && bleLinked -> stringResource(R.string.style_anomaly_hint_ble)
    else -> stringResource(ai.insight?.style.look().hint)
}

@Preview
@Composable
private fun AiHeroCalmPreview() {
    DrivingStyleAnalyzerTheme { AiHeroCard(PreviewSamples.ai(), bleLinked = false, paused = false) }
}

@Preview
@Composable
private fun AiHeroAggressivePreview() {
    DrivingStyleAnalyzerTheme { AiHeroCard(PreviewSamples.ai(DrivingStyle.AGGRESSIVE), bleLinked = false, paused = false) }
}

@Preview
@Composable
private fun AiHeroAnomalyPreview() {
    DrivingStyleAnalyzerTheme { AiHeroCard(PreviewSamples.ai(DrivingStyle.ANOMALY), bleLinked = true, paused = false) }
}

@Preview
@Composable
private fun AiHeroIdlePreview() {
    DrivingStyleAnalyzerTheme { AiHeroCard(AiState(), bleLinked = false, paused = false) }
}
