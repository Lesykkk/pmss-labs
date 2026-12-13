package com.example.drivingstyleanalyzer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Entry point of the dependency graph; all wiring lives in the `di` package. */
@HiltAndroidApp
class DrivingApp : Application()
