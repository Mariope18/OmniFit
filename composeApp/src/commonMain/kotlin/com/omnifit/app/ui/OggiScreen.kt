package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.LcaTrafficLight
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

@Composable
fun OggiScreen(
    profile: UserProfile,
    preferences: UserPreferences,
    personalTemplates: List<WorkoutDayTemplate>,
    personalMesocycles: List<Mesocycle>,
    coachMesocycles: List<Mesocycle>,
    coachTemplates: List<WorkoutDayTemplate>,
    logs: List<WorkoutSessionLog>,
    lcaStatus: LcaTrafficLight,
    onLcaChange: (LcaTrafficLight) -> Unit,
    onNewSingle: () -> Unit,
    onEditSingle: (WorkoutDayTemplate) -> Unit,
    onDeleteSingle: (WorkoutDayTemplate) -> Unit,
    onOpenSingle: (WorkoutDayTemplate) -> Unit,
    onNewMesocycle: () -> Unit,
    onEditMesocycle: (Mesocycle) -> Unit,
    onDeleteMesocycle: (Mesocycle) -> Unit,
    onSelectMesocycleWeek: (Mesocycle, Int) -> Unit,
    onEditMesoDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onOpenMesoDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onCloneCoachToPersonal: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val isCoach = profile.coachEnabled && profile.activeMode == AppMode.COACH

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isCoach) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("Spazio Coach", color = t.muted, fontSize = 12.sp)
                    Text("Ciao ${profile.displayName}", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Surface(color = t.okBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = if (coachMesocycles.isNotEmpty() || coachTemplates.isNotEmpty()) "Programma attivo" else "In attesa Coach",
                        color = t.ok,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (coachMesocycles.isEmpty() && coachTemplates.isEmpty()) {
                OmniFitCard {
                    OmniFitSectionLabel("Programmazione Coach")
                    Text("Nessuna scheda Coach pubblicata", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Nella Milestone 6 collegheremo direttamente Firebase al progetto Personal Nutrition per ricevere qui le schede, i target PT e le note settimanali.",
                        color = t.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            } else {
                coachMesocycles.forEach { meso ->
                    MesocycleCard(
                        meso = meso,
                        isCoachReadOnly = true,
                        onSelectWeek = { wk -> onSelectMesocycleWeek(meso, wk) },
                        onEditMeso = {},
                        onDeleteMeso = {},
                        onEditDay = { _, _ -> },
                        onOpenDay = { wk, d -> onOpenMesoDay(meso, wk, d) }
                    )
                }
                coachTemplates.forEach { tpl ->
                    OmniFitCard {
                        Text(tpl.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        tpl.coachWeekNotes?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(note, color = t.muted, fontSize = 12.sp)
                        }
                        OmniFitPillButton(
                            text = "Inizia ${tpl.name}",
                            onClick = { onOpenSingle(tpl) },
                            primary = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // LCA Traffic Light (ONLY in Coach mode)
            OmniFitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OmniFitSectionLabel("Semaforo LCA · Ginocchio Dx")
                    val tone = lcaColors(lcaStatus)
                    Surface(color = tone.second, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = lcaStatus.label,
                            color = tone.first,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LcaTrafficLight.entries.forEach { lvl ->
                        val (fg, bg) = lcaColors(lvl)
                        val selected = lvl == lcaStatus
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(t.buttonRadius))
                                .clickable { onLcaChange(lvl) },
                            shape = RoundedCornerShape(t.buttonRadius),
                            color = if (selected) bg else t.surface2,
                            border = BorderStroke(1.5.dp, if (selected) fg else t.border)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lvl.label,
                                    color = if (selected) fg else t.muted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Text(lcaStatus.rule, color = t.muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
        } else {
            // PERSONAL MODE
            Column {
                Text("Spazio personale · piani separati", color = t.muted, fontSize = 12.sp)
                Text("Le tue Schede", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniFitPillButton(
                    text = "+ Nuova Scheda",
                    onClick = onNewSingle,
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
                OmniFitPillButton(
                    text = "+ Nuovo Mesociclo",
                    onClick = onNewMesocycle,
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (profile.coachEnabled && (coachMesocycles.isNotEmpty() || coachTemplates.isNotEmpty())) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(t.buttonRadius))
                        .clickable(onClick = onCloneCoachToPersonal),
                    shape = RoundedCornerShape(t.buttonRadius),
                    color = t.accentSoft
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = t.accentSoftFg, modifier = Modifier.size(15.dp))
                        Text(
                            text = "  Duplica da scheda Coach",
                            color = t.accentSoftFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Mesocicli
            OmniFitSectionLabel("Mesocicli (${personalMesocycles.size})")
            if (personalMesocycles.isEmpty()) {
                OmniFitCard(tonal = true) {
                    Text(
                        text = "Nessun mesociclo attivo. Premi \"+ Nuovo Mesociclo\" per crearlo in 3 passi.",
                        color = t.muted,
                        fontSize = 12.sp
                    )
                }
            } else {
                personalMesocycles.forEach { meso ->
                    MesocycleCard(
                        meso = meso,
                        isCoachReadOnly = false,
                        onSelectWeek = { wk -> onSelectMesocycleWeek(meso, wk) },
                        onEditMeso = { onEditMesocycle(meso) },
                        onDeleteMeso = { onDeleteMesocycle(meso) },
                        onEditDay = { wk, d -> onEditMesoDay(meso, wk, d) },
                        onOpenDay = { wk, d -> onOpenMesoDay(meso, wk, d) }
                    )
                }
            }

            // Schede Singole
            OmniFitSectionLabel("Schede Singole (${personalTemplates.size})")
            if (personalTemplates.isEmpty()) {
                OmniFitCard(tonal = true) {
                    Text(
                        text = "Nessuna scheda singola. Premi \"+ Nuova Scheda\" (Card Guidato o Testo Keep).",
                        color = t.muted,
                        fontSize = 12.sp
                    )
                }
            } else {
                personalTemplates.forEach { single ->
                    OmniFitCard {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(single.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${single.exercises.size} esercizi" +
                                    if (single.warmupNote.isNotBlank()) " · Risc.: ${single.warmupNote}" else "",
                                color = t.muted,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OmniFitPillButton(
                                text = "Apri",
                                onClick = { onOpenSingle(single) },
                                primary = true,
                                modifier = Modifier.weight(1f)
                            )
                            OmniFitPillButton(
                                text = "Modifica",
                                onClick = { onEditSingle(single) },
                                primary = false
                            )
                            IconButton(
                                onClick = { onDeleteSingle(single) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(t.buttonRadius))
                                    .background(t.errBg)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = t.err, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 7-day weekly rhythm strip from REAL SQLite logs
        WeeklyRhythmCard(logs = logs, autoSyncCalendar = preferences.autoSyncCalendar)
    }
}

@Composable
private fun MesocycleCard(
    meso: Mesocycle,
    isCoachReadOnly: Boolean,
    onSelectWeek: (Int) -> Unit,
    onEditMeso: () -> Unit,
    onDeleteMeso: () -> Unit,
    onEditDay: (Int, WorkoutDayTemplate) -> Unit,
    onOpenDay: (Int, WorkoutDayTemplate) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val selectedWeek = meso.weeks.firstOrNull { it.weekNumber == meso.selectedWeek } ?: meso.weeks.firstOrNull()

    OmniFitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(meso.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${meso.weeks.size} sett · ${meso.splitName}" +
                        if (meso.deloadLastWeek) " · Scarico finale" else "",
                    color = t.muted,
                    fontSize = 12.sp
                )
            }
            if (!isCoachReadOnly) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OmniFitPillButton(text = "Modifica", onClick = onEditMeso, primary = false)
                    IconButton(
                        onClick = onDeleteMeso,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(t.buttonRadius))
                            .background(t.errBg)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = t.err, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (meso.weeks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                meso.weeks.forEach { wk ->
                    val active = wk.weekNumber == selectedWeek?.weekNumber
                    OmniFitPillButton(
                        text = "S${wk.weekNumber}" + if (wk.isDeload) " · Scarico" else "",
                        onClick = { onSelectWeek(wk.weekNumber) },
                        primary = active
                    )
                }
            }
        }

        selectedWeek?.days?.forEach { day ->
            val totalSets = day.exercises.sumOf { it.setsCount }
            Surface(
                shape = RoundedCornerShape(t.inputRadius),
                color = t.surface2,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(day.name, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${day.exercises.size} es. · $totalSets serie · " +
                                if (selectedWeek.isDeload) "Scarico" else "Progressione",
                            color = t.muted,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isCoachReadOnly) {
                            OmniFitPillButton(
                                text = "Mod.",
                                onClick = { onEditDay(selectedWeek.weekNumber, day) },
                                primary = false
                            )
                        }
                        OmniFitPillButton(
                            text = "Apri",
                            onClick = { onOpenDay(selectedWeek.weekNumber, day) },
                            primary = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyRhythmCard(
    logs: List<WorkoutSessionLog>,
    autoSyncCalendar: Boolean
) {
    val t = LocalOmniFitTokens.current
    val tz = TimeZone.currentSystemDefault()
    val today = Clock.System.now().toLocalDateTime(tz).date
    val dayOfWeekIndex = today.dayOfWeek.ordinal // 0 = Monday .. 6 = Sunday
    val monday = today.minus(dayOfWeekIndex, DateTimeUnit.DAY)
    val trainedDates = logs.map {
        Instant.fromEpochMilliseconds(it.completedAtEpochMs).toLocalDateTime(tz).date
    }.toSet()
    val labels = listOf("L", "M", "M", "G", "V", "S", "D")

    OmniFitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OmniFitSectionLabel("Ritmo settimana")
            Text(
                text = if (autoSyncCalendar) "Sync attivo (M5)" else "Offline",
                color = if (autoSyncCalendar) t.ok else t.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { offset, letter ->
                val date = monday.minus(-offset, DateTimeUnit.DAY)
                val isDone = date in trainedDates
                val isToday = date == today
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(letter, color = t.muted, fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (isDone) t.accent else t.surface2)
                            .border(
                                width = if (isToday && !isDone) 2.dp else 0.dp,
                                color = if (isToday && !isDone) t.accent else t.surface2,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDone) "✓" else if (isToday) "•" else "",
                            color = if (isDone) t.accentFg else t.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun lcaColors(status: LcaTrafficLight) = when (status) {
    LcaTrafficLight.GREEN -> LocalOmniFitTokens.current.ok to LocalOmniFitTokens.current.okBg
    LcaTrafficLight.YELLOW -> LocalOmniFitTokens.current.warn to LocalOmniFitTokens.current.warnBg
    LcaTrafficLight.RED -> LocalOmniFitTokens.current.err to LocalOmniFitTokens.current.errBg
}
