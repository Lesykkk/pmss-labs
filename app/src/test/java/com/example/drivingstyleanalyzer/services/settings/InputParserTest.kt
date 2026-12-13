package com.example.drivingstyleanalyzer.services.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** Edge cases of user input: nothing the user types may crash the app or reach the services. */
class InputParserTest {
    private fun parse(text: String, field: SettingsField = SettingsField.BRAKING_THRESHOLD) = InputParser.parse(text, field)

    private fun error(text: String, field: SettingsField = SettingsField.BRAKING_THRESHOLD) =
        (parse(text, field) as ParseResult.Invalid).error

    @Test
    fun acceptsDotCommaAndSpaces() {
        assertEquals(ParseResult.Valid(3.5f), parse("3.5"))
        assertEquals(ParseResult.Valid(3.5f), parse("3,5"))
        assertEquals(ParseResult.Valid(4f), parse("  4 "))
        assertEquals(ParseResult.Valid(15f), parse("15"))
        assertEquals(ParseResult.Valid(1f), parse("1"))
    }

    @Test
    fun rejectsEmptyAndBlank() {
        assertEquals(FieldError.Empty, error(""))
        assertEquals(FieldError.Empty, error("   "))
    }

    @Test
    fun rejectsTextAndSpecialNumbers() {
        listOf("abc", "3,5a", "NaN", "Infinity", "1e3", "--1", "3..5", ".5", "5.", "+3", "3,5,1", "٣").forEach { text ->
            assertEquals(text, FieldError.NotANumber, error(text))
        }
    }

    @Test
    fun rejectsTooLongInput() {
        assertEquals(FieldError.TooLong, error("1234567"))
        assertEquals(FieldError.TooLong, error("3.000000000"))
    }

    @Test
    fun rejectsValuesOutsideTheRange() {
        val range = FieldError.OutOfRange(1f, 15f)
        assertEquals(range, error("0"))
        assertEquals(range, error("0,5"))
        assertEquals(range, error("-3"))
        assertEquals(range, error("15,1"))
        assertEquals(range, error("999"))
    }

    @Test
    fun integerFieldsRejectFractions() {
        assertEquals(FieldError.NotInteger, error("60.5", SettingsField.ANOMALY_CONFIDENCE))
        assertEquals(ParseResult.Valid(60f), parse("60", SettingsField.ANOMALY_CONFIDENCE))
        assertEquals(FieldError.OutOfRange(50f, 99f), error("100", SettingsField.ANOMALY_CONFIDENCE))
        assertEquals(FieldError.OutOfRange(1f, 60f), error("0", SettingsField.ALERT_COOLDOWN))
    }

    @Test
    fun formatsWithDecimalComma() {
        assertEquals("3", InputParser.format(3f))
        assertEquals("3,5", InputParser.format(3.5f))
        assertEquals("2,7", InputParser.format(2.66f))
        assertEquals("10", InputParser.format(10.02f))
    }
}
