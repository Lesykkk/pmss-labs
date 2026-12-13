package com.example.drivingstyleanalyzer.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf

/** One snackbar host for the whole app, provided by MainScreen; screens show their messages through it. */
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }
