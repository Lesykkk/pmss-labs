package com.example.drivingstyleanalyzer.ui.main

import com.example.drivingstyleanalyzer.models.UserMessage

data class MainState(val tab: AppTab = AppTab.DASHBOARD)

sealed interface MainAction {
    /** Activity resumed: start reading the sensor. */
    data object Start : MainAction
    /** Activity paused: stop the sensor and the torch. */
    data object Stop : MainAction
    data class SelectTab(val tab: AppTab) : MainAction
}

sealed interface MainEvent {
    data class ShowMessage(val message: UserMessage) : MainEvent
}
