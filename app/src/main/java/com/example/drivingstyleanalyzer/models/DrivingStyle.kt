package com.example.drivingstyleanalyzer.models

enum class DrivingStyle { CALM, AGGRESSIVE, ANOMALY }

data class AiInsight(
    val style: DrivingStyle,
    val confidence: Float,
    val probabilities: List<Float>,
    val inferenceUs: Long = 0
)
