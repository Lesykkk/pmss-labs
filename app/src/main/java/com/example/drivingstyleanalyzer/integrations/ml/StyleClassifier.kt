package com.example.drivingstyleanalyzer.integrations.ml

import com.example.drivingstyleanalyzer.models.AiInsight

/** Anything that turns a window of accelerometer values into probabilities of DrivingStyle. */
fun interface StyleClassifier {
    fun classify(window: FloatArray): AiInsight
}
