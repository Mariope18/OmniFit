package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.ui.components.fmtClock
import com.omnifit.app.ui.components.monthFullIt
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun CalendarDialog(
    logs: List<WorkoutSessionLog>,
    autoSyncCalendar: Boolean,
    onDismiss: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val tz = TimeZone.currentSystemDefault()
    val today = remember { Clock.System.now().toLocalDateTime(tz).date }

    var displayYear by remember { mutableIntStateOf(today.year) }
    var displayMonth by remember { mutableIntStateOf(today.monthNumber) }
    var selectedDate by remember { mutableStateOf(today) }

    val logsByDate = remember(logs) {
        logs.groupBy { Instant.fromEpochMilliseconds(it.completedAtEpochMs).toLocalDateTime(tz).date }
    }

    val daysInMonth = daysInYearMonth(displayYear, displayMonth)
    val firstWeekdayOffset = LocalDate(displayYear, displayMonth, 1).dayOfWeek.ordinal // 0=Mon..6=Sun
    val selectedLogs = logsByDate[selectedDate].orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${monthFullIt.getOrElse(displayMonth - 1) { "" }} $displayYear",
                        color = t.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (autoSyncCalendar) "Google Calendar \"Workout\" (M5)" else "Storico locale offline · ${logs.size} sedute",
                        color = if (autoSyncCalendar) t.ok else t.muted,
                        fontSize = 11.sp
                    )
                }
                Row {
                    IconButton(onClick = {
                        if (displayMonth == 1) {
                            displayMonth = 12
                            displayYear -= 1
                        } else displayMonth -= 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mese precedente", tint = t.text)
                    }
                    IconButton(onClick = {
                        if (displayMonth == 12) {
                            displayMonth = 1
                            displayYear += 1
                        } else displayMonth += 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mese successivo", tint = t.text)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("L", "M", "M", "G", "V", "S", "D").forEach { d ->
                        Text(
                            text = d,
                            color = t.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val totalCells = firstWeekdayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - firstWeekdayOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Box(modifier = Modifier.weight(1f).height(34.dp))
                                } else {
                                    val cellDate = LocalDate(displayYear, displayMonth, dayNum)
                                    val hasLogs = logsByDate[cellDate]?.isNotEmpty() == true
                                    val isToday = cellDate == today
                                    val isSelected = cellDate == selectedDate

                                    val bg = when {
                                        isSelected && hasLogs -> t.accent
                                        hasLogs -> t.accentSoft
                                        else -> Color.Transparent
                                    }
                                    val fg = when {
                                        isSelected && hasLogs -> t.accentFg
                                        hasLogs -> t.accentSoftFg
                                        isSelected -> t.text
                                        else -> t.muted
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(bg)
                                            .border(
                                                width = if (isSelected || isToday) 1.5.dp else 0.dp,
                                                color = when {
                                                    isSelected -> t.accent
                                                    isToday -> t.accent.copy(alpha = 0.6f)
                                                    else -> Color.Transparent
                                                },
                                                shape = CircleShape
                                            )
                                            .clickable { selectedDate = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            color = fg,
                                            fontSize = 12.sp,
                                            fontWeight = if (hasLogs || isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Logs detail for selected day
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.surface2,
                    border = BorderStroke(1.dp, t.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${selectedDate.dayOfMonth} ${monthFullIt.getOrElse(selectedDate.monthNumber - 1) { "" }}",
                            color = t.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedLogs.isEmpty()) {
                            Text("Nessuna seduta registrata in questo giorno.", color = t.muted, fontSize = 11.sp)
                        } else {
                            selectedLogs.forEach { log ->
                                val modeTxt = if (log.source == WorkoutSource.COACH) "Coach" else "Personale"
                                val doneSets = log.exercises.sumOf { ex -> ex.sets.count { it.completed } }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(log.workoutName, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("$modeTxt · ${fmtClock(log.durationSec)} · $doneSets serie", color = t.accent, fontSize = 11.sp)
                                    if (log.sessionNote.isNotBlank()) {
                                        Text("\"${log.sessionNote}\"", color = t.muted, fontSize = 11.sp, fontStyle = FontStyle.Italic)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi", color = t.accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun daysInYearMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
    else -> 30
}
