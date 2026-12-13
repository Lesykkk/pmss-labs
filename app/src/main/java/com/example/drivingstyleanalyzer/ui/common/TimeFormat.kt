package com.example.drivingstyleanalyzer.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM HH:mm:ss").withZone(ZoneId.systemDefault())

fun formatTime(timestampMs: Long): String = timeFormatter.format(Instant.ofEpochMilli(timestampMs))

fun formatDateTime(timestampMs: Long): String = dateTimeFormatter.format(Instant.ofEpochMilli(timestampMs))
