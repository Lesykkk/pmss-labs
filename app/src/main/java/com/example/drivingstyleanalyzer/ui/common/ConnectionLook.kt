package com.example.drivingstyleanalyzer.ui.common

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.integrations.ble.ConnectionState
import com.example.drivingstyleanalyzer.repositories.telemetry.SyncStatus
import com.example.drivingstyleanalyzer.ui.theme.Amber
import com.example.drivingstyleanalyzer.ui.theme.AmberContainer
import com.example.drivingstyleanalyzer.ui.theme.Blue
import com.example.drivingstyleanalyzer.ui.theme.BlueContainer
import com.example.drivingstyleanalyzer.ui.theme.Green
import com.example.drivingstyleanalyzer.ui.theme.GreenContainer
import com.example.drivingstyleanalyzer.ui.theme.Muted
import com.example.drivingstyleanalyzer.ui.theme.MutedContainer
import com.example.drivingstyleanalyzer.ui.theme.Red
import com.example.drivingstyleanalyzer.ui.theme.RedContainer

data class ChipLook(@param:StringRes val text: Int, val container: Color, val content: Color)

fun SyncStatus.look(): ChipLook = when (this) {
    SyncStatus.IDLE -> ChipLook(R.string.cloud_idle, MutedContainer, Muted)
    SyncStatus.SYNCING -> ChipLook(R.string.cloud_syncing, GreenContainer, Green)
    SyncStatus.PENDING -> ChipLook(R.string.cloud_pending, AmberContainer, Amber)
    SyncStatus.SYNCED -> ChipLook(R.string.cloud_synced, GreenContainer, Green)
    SyncStatus.FAILED -> ChipLook(R.string.cloud_failed, RedContainer, Red)
}

fun ConnectionState.look(): ChipLook = when (this) {
    ConnectionState.DISCONNECTED -> ChipLook(R.string.ble_disconnected, MutedContainer, Muted)
    ConnectionState.SCANNING -> ChipLook(R.string.ble_scanning, BlueContainer, Blue)
    ConnectionState.CONNECTING -> ChipLook(R.string.ble_connecting, BlueContainer, Blue)
    ConnectionState.CONNECTED -> ChipLook(R.string.ble_connected, BlueContainer, Blue)
    ConnectionState.DATA_TRANSFER -> ChipLook(R.string.ble_data_transfer, BlueContainer, Blue)
}
