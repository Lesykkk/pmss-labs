package com.example.drivingstyleanalyzer.ui.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.services.settings.FieldError
import com.example.drivingstyleanalyzer.services.settings.InputParser
import com.example.drivingstyleanalyzer.services.settings.SettingsField
import com.example.drivingstyleanalyzer.ui.common.text
import com.example.drivingstyleanalyzer.ui.settings.FieldState
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme

/** Numeric input with unit, allowed range as a hint, and the validation error in place of the hint. */
@Composable
fun ThresholdField(
    label: String,
    unit: String,
    field: SettingsField,
    state: FieldState,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val error = state.error
    OutlinedTextField(
        value = state.text,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        suffix = { Text(unit) },
        singleLine = true,
        isError = error != null,
        supportingText = {
            Text(error?.text() ?: stringResource(R.string.field_range, InputParser.format(field.min), InputParser.format(field.max)))
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (field.integer) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Next
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun ThresholdFieldPreview() {
    DrivingStyleAnalyzerTheme {
        ThresholdField("Різкий поворот", "м/с²", SettingsField.TURN_THRESHOLD, FieldState("abc", FieldError.NotANumber), onChange = {})
    }
}
