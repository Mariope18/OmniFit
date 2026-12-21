package com.omnifit.app.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.shared.domain.ResolvedActiveProgram
import com.omnifit.shared.model.ActiveProgramKind
import com.omnifit.shared.model.ActiveProgramSelection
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
    resolvedActiveProgram: ResolvedActiveProgram?,
    logs: List<WorkoutSessionLog>,
    lcaStatus: LcaTrafficLight,
    onLcaChange: (LcaTrafficLight) -> Unit,
    onSetActiveProgram: (ActiveProgramSelection?) -> Unit,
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
            // PERSONAL MODE — Active Program Card on top + Hybrid Compact Archive below
            PersonalOggiContent(
                profile = profile,
                personalTemplates = personalTemplates,
                personalMesocycles = personalMesocycles,
                coachMesocycles = coachMesocycles,
                coachTemplates = coachTemplates,
                resolvedActiveProgram = resolvedActiveProgram,
                onSetActiveProgram = onSetActiveProgram,
                onNewSingle = onNewSingle,
                onEditSingle = onEditSingle,
                onDeleteSingle = onDeleteSingle,
                onOpenSingle = onOpenSingle,
                onNewMesocycle = onNewMesocycle,
                onEditMesocycle = onEditMesocycle,
                onDeleteMesocycle = onDeleteMesocycle,
                onSelectMesocycleWeek = onSelectMesocycleWeek,
                onEditMesoDay = onEditMesoDay,
                onOpenMesoDay = onOpenMesoDay,
                onCloneCoachToPersonal = onCloneCoachToPersonal
            )
        }

        // 7-day weekly rhythm strip from REAL SQLite logs
        WeeklyRhythmCard(logs = logs, autoSyncCalendar = preferences.autoSyncCalendar)
    }
}

@Composable
private fun PersonalOggiContent(
    profile: UserProfile,
    personalTemplates: List<WorkoutDayTemplate>,
    personalMesocycles: List<Mesocycle>,
    coachMesocycles: List<Mesocycle>,
    coachTemplates: List<WorkoutDayTemplate>,
    resolvedActiveProgram: ResolvedActiveProgram?,
    onSetActiveProgram: (ActiveProgramSelection?) -> Unit,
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
    val hasAnyPrograms = personalMesocycles.isNotEmpty() || personalTemplates.isNotEmpty()

    // 1. Header & creation buttons
    Column {
        Text("Spazio personale · piani separati", color = t.muted, fontSize = 12.sp)
        Text("Oggi", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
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

    // 2. Top "Programma Attivo" Card
    when (resolvedActiveProgram) {
        is ResolvedActiveProgram.ActiveMesocycle -> {
            ActiveMesocycleHeroCard(
                active = resolvedActiveProgram,
                onDeactivate = { onSetActiveProgram(null) },
                onSelectWeek = { wk -> onSelectMesocycleWeek(resolvedActiveProgram.mesocycle, wk) },
                onEditMeso = { onEditMesocycle(resolvedActiveProgram.mesocycle) },
                onEditDay = { wk, d -> onEditMesoDay(resolvedActiveProgram.mesocycle, wk, d) },
                onOpenDay = { wk, d -> onOpenMesoDay(resolvedActiveProgram.mesocycle, wk, d) }
            )
        }
        is ResolvedActiveProgram.ActiveSingle -> {
            ActiveSingleHeroCard(
                template = resolvedActiveProgram.template,
                onDeactivate = { onSetActiveProgram(null) },
                onOpenSingle = { onOpenSingle(resolvedActiveProgram.template) },
                onEditSingle = { onEditSingle(resolvedActiveProgram.template) }
            )
        }
        null -> {
            OmniFitCard(tonal = true) {
                OmniFitSectionLabel("Programma attivo")
                Text("Nessun programma attivo", color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (hasAnyPrograms) {
                        "Tocca un mesociclo o una scheda nell'archivio qui sotto e premi ★ Rendi attivo per averlo sempre pronto qui e nel tab Seduta."
                    } else {
                        "Crea la tua prima Scheda o Mesociclo con i pulsanti qui sopra: diventerà subito il tuo Programma Attivo."
                    },
                    color = t.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }

    // 3. Hybrid Compact Archive (Segmented Switcher + Smart Search + 1-Line Expandable Rows)
    if (hasAnyPrograms) {
        var archiveTab by remember {
            mutableIntStateOf(if (personalMesocycles.isEmpty() && personalTemplates.isNotEmpty()) 1 else 0)
        }
        var searchOpenManual by remember { mutableStateOf(false) }
        var searchQuery by remember { mutableStateOf("") }
        var expandedRowKey by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(personalMesocycles.isEmpty(), personalTemplates.isEmpty()) {
            if (archiveTab == 0 && personalMesocycles.isEmpty() && personalTemplates.isNotEmpty()) {
                archiveTab = 1
            } else if (archiveTab == 1 && personalTemplates.isEmpty() && personalMesocycles.isNotEmpty()) {
                archiveTab = 0
            }
        }

        val currentCount = if (archiveTab == 0) personalMesocycles.size else personalTemplates.size
        val showSearch = searchOpenManual || currentCount >= 5 || searchQuery.isNotBlank()
        val activeMesoId = (resolvedActiveProgram as? ResolvedActiveProgram.ActiveMesocycle)?.mesocycle?.id
        val activeSingleId = (resolvedActiveProgram as? ResolvedActiveProgram.ActiveSingle)?.template?.id

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OmniFitSectionLabel("Archivio programmi")
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (showSearch) t.accentSoft else t.surface2)
                        .border(1.dp, if (showSearch) t.accent.copy(alpha = 0.5f) else t.border, CircleShape)
                        .clickable {
                            if (showSearch && searchQuery.isNotBlank()) {
                                searchQuery = ""
                                searchOpenManual = false
                            } else {
                                searchOpenManual = !searchOpenManual
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Cerca programmi",
                        tint = if (showSearch) t.accentSoftFg else t.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            OmniFitSegmentedRow(
                options = listOf(
                    "Mesocicli (${personalMesocycles.size})",
                    "Schede (${personalTemplates.size})"
                ),
                selectedIndex = archiveTab,
                onSelect = { idx ->
                    archiveTab = idx
                    expandedRowKey = null
                }
            )

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cerca per nome o esercizio...", color = t.muted, fontSize = 13.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = t.muted, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Pulisci ricerca", tint = t.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = t.accent,
                        unfocusedBorderColor = t.border,
                        focusedContainerColor = t.surface2,
                        unfocusedContainerColor = t.surface2,
                        focusedTextColor = t.text,
                        unfocusedTextColor = t.text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val q = searchQuery.trim()
            if (archiveTab == 0) {
                val filteredMesos = if (q.isBlank()) {
                    personalMesocycles
                } else {
                    personalMesocycles.filter { meso ->
                        meso.name.contains(q, ignoreCase = true) ||
                            meso.splitName.contains(q, ignoreCase = true) ||
                            meso.templateDays.any { d ->
                                d.name.contains(q, ignoreCase = true) ||
                                    d.exercises.any { it.name.contains(q, ignoreCase = true) }
                            } ||
                            meso.weeks.any { w ->
                                w.days.any { d ->
                                    d.name.contains(q, ignoreCase = true) ||
                                        d.exercises.any { it.name.contains(q, ignoreCase = true) }
                                }
                            }
                    }
                }

                if (filteredMesos.isEmpty()) {
                    OmniFitCard(tonal = true) {
                        Text(
                            text = if (q.isNotBlank()) {
                                "Nessun mesociclo trovato per \"$q\"."
                            } else {
                                "Nessun mesociclo salvato. Premi \"+ Nuovo Mesociclo\" per crearlo in 3 passi."
                            },
                            color = t.muted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredMesos.forEach { meso ->
                            val rowKey = "meso:${meso.id}"
                            val isActive = meso.id == activeMesoId
                            val isExpanded = expandedRowKey == rowKey
                            val currentWeek = meso.weeks.firstOrNull { it.weekNumber == meso.selectedWeek }
                                ?: meso.weeks.firstOrNull()

                            CompactArchiveRowCard(
                                title = meso.name,
                                subtitle = "${meso.weeks.size} sett · ${meso.splitName} · S${currentWeek?.weekNumber ?: 1}",
                                isActive = isActive,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedRowKey = if (isExpanded) null else rowKey }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isActive) {
                                        OmniFitPillButton(
                                            text = "Disattiva",
                                            onClick = {
                                                onSetActiveProgram(null)
                                                expandedRowKey = null
                                            },
                                            primary = false,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        OmniFitPillButton(
                                            text = "★ Rendi attivo",
                                            onClick = {
                                                onSetActiveProgram(ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, meso.id))
                                                expandedRowKey = null
                                            },
                                            primary = false,
                                            soft = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OmniFitPillButton(
                                        text = "Modifica",
                                        onClick = { onEditMesocycle(meso) },
                                        primary = false
                                    )
                                    IconButton(
                                        onClick = { onDeleteMesocycle(meso) },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(t.buttonRadius))
                                            .background(t.errBg)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Elimina mesociclo",
                                            tint = t.err,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (!isActive && currentWeek != null && currentWeek.days.isNotEmpty()) {
                                    Text(
                                        text = "Avvia giornata al volo (S${currentWeek.weekNumber}):",
                                        color = t.muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        currentWeek.days.forEach { day ->
                                            OmniFitPillButton(
                                                text = "▶ ${day.name}",
                                                onClick = { onOpenMesoDay(meso, currentWeek.weekNumber, day) },
                                                primary = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val filteredSingles = if (q.isBlank()) {
                    personalTemplates
                } else {
                    personalTemplates.filter { single ->
                        single.name.contains(q, ignoreCase = true) ||
                            single.warmupNote.contains(q, ignoreCase = true) ||
                            single.exercises.any { it.name.contains(q, ignoreCase = true) }
                    }
                }

                if (filteredSingles.isEmpty()) {
                    OmniFitCard(tonal = true) {
                        Text(
                            text = if (q.isNotBlank()) {
                                "Nessuna scheda singola trovata per \"$q\"."
                            } else {
                                "Nessuna scheda singola salvata. Premi \"+ Nuova Scheda\" (Card Guidato o Testo Keep)."
                            },
                            color = t.muted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredSingles.forEach { single ->
                            val rowKey = "single:${single.id}"
                            val isActive = single.id == activeSingleId
                            val isExpanded = expandedRowKey == rowKey
                            val totalSets = single.exercises.sumOf { it.setsCount }

                            CompactArchiveRowCard(
                                title = single.name,
                                subtitle = "${single.exercises.size} esercizi · $totalSets serie" +
                                    if (single.warmupNote.isNotBlank()) " · ${single.warmupNote}" else "",
                                isActive = isActive,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedRowKey = if (isExpanded) null else rowKey }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isActive) {
                                        OmniFitPillButton(
                                            text = "Disattiva",
                                            onClick = {
                                                onSetActiveProgram(null)
                                                expandedRowKey = null
                                            },
                                            primary = false,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        OmniFitPillButton(
                                            text = "★ Rendi attivo",
                                            onClick = {
                                                onSetActiveProgram(ActiveProgramSelection(ActiveProgramKind.SINGLE, single.id))
                                                expandedRowKey = null
                                            },
                                            primary = false,
                                            soft = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OmniFitPillButton(
                                        text = "Avvia al volo",
                                        onClick = { onOpenSingle(single) },
                                        primary = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OmniFitPillButton(
                                        text = "Modifica scheda",
                                        onClick = { onEditSingle(single) },
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onDeleteSingle(single) },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(t.buttonRadius))
                                            .background(t.errBg)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Elimina scheda",
                                            tint = t.err,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveMesocycleHeroCard(
    active: ResolvedActiveProgram.ActiveMesocycle,
    onDeactivate: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onEditMeso: () -> Unit,
    onEditDay: (Int, WorkoutDayTemplate) -> Unit,
    onOpenDay: (Int, WorkoutDayTemplate) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val meso = active.mesocycle
    val currentWeek = active.currentWeek

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.5.dp, t.accent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = t.accentSoft,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "★ PROGRAMMA ATTIVO",
                        color = t.accentSoftFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OmniFitPillButton(text = "Modifica", onClick = onEditMeso, primary = false)
                    OmniFitPillButton(text = "Disattiva", onClick = onDeactivate, primary = false)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(meso.name, color = t.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "${meso.weeks.size} sett · ${meso.splitName}" +
                        if (meso.deloadLastWeek) " · Scarico finale" else "",
                    color = t.muted,
                    fontSize = 12.sp
                )
            }

            if (meso.weeks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    meso.weeks.forEach { wk ->
                        val selected = wk.weekNumber == currentWeek?.weekNumber
                        OmniFitPillButton(
                            text = "S${wk.weekNumber}" + if (wk.isDeload) " · Scarico" else "",
                            onClick = { onSelectWeek(wk.weekNumber) },
                            primary = selected
                        )
                    }
                }
            }

            currentWeek?.days?.forEach { day ->
                val totalSets = day.exercises.sumOf { it.setsCount }
                val isSuggested = day.id == active.nextSuggestedDay?.id
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.surface2,
                    border = if (isSuggested) BorderStroke(1.dp, t.accent.copy(alpha = 0.55f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = day.name,
                                    color = t.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isSuggested) {
                                    Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                        Text(
                                            text = "Prossima",
                                            color = t.accentSoftFg,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${day.exercises.size} es. · $totalSets serie · " +
                                    if (currentWeek.isDeload) "Scarico" else "Progressione",
                                color = t.muted,
                                fontSize = 11.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OmniFitPillButton(
                                text = "Mod.",
                                onClick = { onEditDay(currentWeek.weekNumber, day) },
                                primary = false
                            )
                            OmniFitPillButton(
                                text = "Inizia",
                                onClick = { onOpenDay(currentWeek.weekNumber, day) },
                                primary = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSingleHeroCard(
    template: WorkoutDayTemplate,
    onDeactivate: () -> Unit,
    onOpenSingle: () -> Unit,
    onEditSingle: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val totalSets = template.exercises.sumOf { it.setsCount }
    val previewLine = if (template.exercises.isNotEmpty()) {
        template.exercises.take(3).joinToString(" · ") { it.name } +
            if (template.exercises.size > 3) " · +${template.exercises.size - 3}" else ""
    } else ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.5.dp, t.accent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = t.accentSoft,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "★ PROGRAMMA ATTIVO",
                        color = t.accentSoftFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                OmniFitPillButton(text = "Disattiva", onClick = onDeactivate, primary = false)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(template.name, color = t.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "${template.exercises.size} esercizi · $totalSets serie" +
                        if (template.warmupNote.isNotBlank()) " · Risc.: ${template.warmupNote}" else "",
                    color = t.muted,
                    fontSize = 12.sp
                )
                if (previewLine.isNotBlank()) {
                    Text(
                        text = previewLine,
                        color = t.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniFitPillButton(
                    text = "Inizia seduta",
                    onClick = onOpenSingle,
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
                OmniFitPillButton(
                    text = "Modifica",
                    onClick = onEditSingle,
                    primary = false
                )
            }
        }
    }
}

@Composable
private fun CompactArchiveRowCard(
    title: String,
    subtitle: String,
    isActive: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.dp, if (isActive) t.accent.copy(alpha = 0.65f) else t.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            color = t.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = "★ Attivo",
                                    color = t.accentSoftFg,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        color = t.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Chiudi" else "Espandi",
                    tint = t.muted,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = t.border, thickness = 1.dp)
                    expandedContent()
                }
            }
        }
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
