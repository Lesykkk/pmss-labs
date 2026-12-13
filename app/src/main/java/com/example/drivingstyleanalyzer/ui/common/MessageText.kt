package com.example.drivingstyleanalyzer.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.models.UserMessage
import com.example.drivingstyleanalyzer.services.settings.FieldError
import com.example.drivingstyleanalyzer.services.settings.InputParser

@StringRes
fun UserMessage.text(): Int = when (this) {
    UserMessage.GENERIC -> R.string.error_generic
    UserMessage.STORAGE_FULL -> R.string.error_storage_full
    UserMessage.SETTINGS_SAVED -> R.string.settings_saved
    UserMessage.SETTINGS_RESET -> R.string.settings_reset_done
}

@Composable
fun FieldError.text(): String = when (this) {
    FieldError.Empty -> stringResource(R.string.field_error_empty)
    FieldError.TooLong -> stringResource(R.string.field_error_too_long, InputParser.MAX_LENGTH)
    FieldError.NotANumber -> stringResource(R.string.field_error_not_number)
    FieldError.NotInteger -> stringResource(R.string.field_error_not_integer)
    is FieldError.OutOfRange -> stringResource(R.string.field_error_range, InputParser.format(min), InputParser.format(max))
}
