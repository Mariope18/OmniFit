package com.omnifit.app.ui.components

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.pow
import kotlin.math.round

fun fmtIt(value: Double, maxDecimals: Int = 1): String {
    val factor = 10.0.pow(maxDecimals)
    val rounded = round(value * factor) / factor
    val asLong = rounded.toLong()
    if (rounded == asLong.toDouble()) return asLong.toString()
    val raw = rounded.toString()
    val trimmed = if (raw.contains('.')) raw.trimEnd('0').trimEnd('.') else raw
    return trimmed.replace('.', ',')
}

fun fmtClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

private val monthShortIt = listOf(
    "Gen", "Feb", "Mar", "Apr", "Mag", "Giu",
    "Lug", "Ago", "Set", "Ott", "Nov", "Dic"
)

val monthFullIt = listOf(
    "Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno",
    "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre"
)

fun fmtShortDateIt(epochMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    val m = monthShortIt.getOrElse(dt.monthNumber - 1) { "" }
    return "${dt.dayOfMonth} $m"
}

fun fmtRestLabel(restSec: Int): String =
    if (restSec >= 60 && restSec % 60 == 0) "${restSec / 60}'" else "${restSec}s"

fun slugifyId(prefix: String, name: String, epochMs: Long): String {
    val slug = name.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(24)
        .ifEmpty { "item" }
    return "${prefix}_${slug}_$epochMs"
}
