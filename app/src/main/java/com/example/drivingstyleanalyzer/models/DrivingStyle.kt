package com.example.drivingstyleanalyzer.models

/** Classes of the on-device model, in the order of its output tensor. */
enum class DrivingStyle { CALM, AGGRESSIVE, ANOMALY }

data class AiInsight(
    val style: DrivingStyle,
    val confidence: Float,
    val probabilities: List<Float>,
    val inferenceUs: Long = 0
)
