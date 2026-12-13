package com.example.drivingstyleanalyzer.models

data class AiInsight(
    val style: DrivingStyle,
    val confidence: Float,
    val probabilities: List<Float>,
    val inferenceUs: Long = 0
)
