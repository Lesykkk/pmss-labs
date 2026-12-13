package com.example.drivingstyleanalyzer.services.settings

/**
 * Turns what the user typed into a number, or explains why it is not one.
 * Accepts "3", "3.5" and "3,5"; rejects "", "abc", "1e3", "NaN", "Infinity", "--1" and very long input.
 */
object InputParser {
    const val MAX_LENGTH = 6
    private val decimal = Regex("""^-?\d+([.,]\d+)?$""")
    private val integer = Regex("""^-?\d+$""")

    fun parse(text: String, field: SettingsField): ParseResult {
        val value = text.trim()
        if (value.isEmpty()) return ParseResult.Invalid(FieldError.Empty)
        if (!decimal.matches(value)) return ParseResult.Invalid(FieldError.NotANumber)
        if (value.length > MAX_LENGTH) return ParseResult.Invalid(FieldError.TooLong)
        if (field.integer && !integer.matches(value)) return ParseResult.Invalid(FieldError.NotInteger)
        val number = value.replace(',', '.').toFloatOrNull()
        if (number == null || !number.isFinite()) return ParseResult.Invalid(FieldError.NotANumber)
        if (number < field.min || number > field.max) {
            return ParseResult.Invalid(FieldError.OutOfRange(field.min, field.max))
        }
        return ParseResult.Valid(number)
    }

    /** Text for a stored value: "3", "3,5" (Ukrainian decimal comma). */
    fun format(value: Float): String {
        val rounded = Math.round(value * 10f) / 10f
        return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString().replace('.', ',')
    }
}

sealed interface ParseResult {
    data class Valid(val value: Float) : ParseResult
    data class Invalid(val error: FieldError) : ParseResult
}
