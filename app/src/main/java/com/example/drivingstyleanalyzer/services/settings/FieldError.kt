package com.example.drivingstyleanalyzer.services.settings

/** Why a text field cannot be saved. */
sealed interface FieldError {
    data object Empty : FieldError
    data object TooLong : FieldError
    data object NotANumber : FieldError
    data object NotInteger : FieldError
    data class OutOfRange(val min: Float, val max: Float) : FieldError
}
