package co.ke.emun.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")

fun Long.toScheduledLabel(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DISPLAY_FORMATTER)
