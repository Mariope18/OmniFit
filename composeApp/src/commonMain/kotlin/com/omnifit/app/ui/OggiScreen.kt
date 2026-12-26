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
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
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
    personalSchede: List<Mesocycle>,
    coachMesocycles: List<Mesocycle>,
    coachTemplates: List<WorkoutDayTemplate>,
    resolvedActiveProgram: ResolvedActiveProgram?,
    logs: List<WorkoutSessionLog>,
    lcaStatus: LcaTrafficLight,
    onLcaChange: (LcaTrafficLight) -> Unit,
    onSetActiveProgram: (ActiveProgramSelection?) -> Unit,
    onNewScheda: () -> Unit,
    onViewScheda: (Mesocycle) -> Unit,
    onEditScheda: (Mesocycle) -> Unit,
    onDeleteScheda: (Mesocycle) -> Unit,
    onSelectSchedaWeek: (Mesocycle, Int) -> Unit,
    onEditSchedaDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onOpenSchedaDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onOpenCoachSingle: (WorkoutDayTemplate) -> Unit,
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
                    CoachMesocycleCard(
                        meso = meso,
                        onViewScheda = { onViewScheda(meso) },
                        onSelectWeek = { wk -> onSelectSchedaWeek(meso, wk) },
                        onOpenDay = { wk, d -> onOpenSchedaDay(meso, wk, d) }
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
                            onClick = { onOpenCoachSingle(tpl) },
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
            // 7-day weekly rhythm strip from REAL SQLite logs (Coach mode)
            WeeklyRhythmCard(logs = logs, autoSyncCalendar = preferences.autoSyncCalendar)
        } else {
            // PERSONAL MODE — Home: Ritmo Settimana -> Scheda Attiva -> Le tue schede (+ & Cerca)
            PersonalOggiContent(
                profile = profile,
                personalSchede = personalSchede,
                coachMesocycles = coachMesocycles,
                coachTemplates = coachTemplates,
                resolvedActiveProgram = resolvedActiveProgram,
                logs = logs,
                autoSyncCalendar = preferences.autoSyncCalendar,
                onSetActiveProgram = onSetActiveProgram,
                onNewScheda = onNewScheda,
                onViewScheda = onViewScheda,
                onEditScheda = onEditScheda,
                onDeleteScheda = onDeleteScheda,
                onSelectSchedaWeek = onSelectSchedaWeek,
                onEditSchedaDay = onEditSchedaDay,
                onOpenSchedaDay = onOpenSchedaDay,
                onCloneCoachToPersonal = onCloneCoachToPersonal
            )
        }
    }
}

@Composable
private fun PersonalOggiContent(
    profile: UserProfile,
    personalSchede: List<Mesocycle>,
    coachMesocycles: List<Mesocycle>,
    coachTemplates: List<WorkoutDayTemplate>,
    resolvedActiveProgram: ResolvedActiveProgram?,
    logs: List<WorkoutSessionLog>,
    autoSyncCalendar: Boolean,
    onSetActiveProgram: (ActiveProgramSelection?) -> Unit,
    onNewScheda: () -> Unit,
    onViewScheda: (Mesocycle) -> Unit,
    onEditScheda: (Mesocycle) -> Unit,
    onDeleteScheda: (Mesocycle) -> Unit,
    onSelectSchedaWeek: (Mesocycle, Int) -> Unit,
    onEditSchedaDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onOpenSchedaDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onCloneCoachToPersonal: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val hasAnySchede = personalSchede.isNotEmpty()

    // 1. Header (date + greeting + Home)
    val tz = TimeZone.currentSystemDefault()
    val todayDate = Clock.System.now().toLocalDateTime(tz).date
    val weekdayIt = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom").getOrElse(todayDate.dayOfWeek.ordinal) { "" }
    val monthIt = listOf("Gen", "Feb", "Mar", "Apr", "Mag", "Giu", "Lug", "Ago", "Set", "Ott", "Nov", "Dic").getOrElse(todayDate.monthNumber - 1) { "" }
    val greetingSuffix = profile.displayName.trim().takeIf { it.isNotBlank() }?.let { " · Ciao $it" } ?: ""
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$weekdayIt ${todayDate.dayOfMonth} $monthIt$greetingSuffix",
            color = t.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Text("Home", color = t.text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
    }

    // 2. First Card: Ritmo Settimana
    WeeklyRhythmCard(logs = logs, autoSyncCalendar = autoSyncCalendar)

    // 3. Second Card: Scheda Attiva
    when (resolvedActiveProgram) {
        is ResolvedActiveProgram.ActiveMesocycle -> {
            ActiveSchedaHeroCard(
                active = resolvedActiveProgram,
                onSelectWeek = { wk -> onSelectSchedaWeek(resolvedActiveProgram.mesocycle, wk) },
                onViewScheda = { onViewScheda(resolvedActiveProgram.mesocycle) },
                onOpenDay = { wk, d -> onOpenSchedaDay(resolvedActiveProgram.mesocycle, wk, d) }
            )
        }
        else -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(t.cardRadius),
                colors = CardDefaults.cardColors(containerColor = t.surface),
                border = BorderStroke(1.dp, t.accent.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    t.accent.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OmniFitSectionLabel("Scheda attiva")
                    Text("Nessuna scheda attiva", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (hasAnySchede) {
                            "Tocca una scheda in \"Le tue schede\" qui sotto e premi ★ Rendi attiva per averla subito pronta."
                        } else {
                            "Crea la tua prima scheda (libera o a settimane): diventerà subito attiva e pronta per allenarti."
                        },
                        color = t.muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    if (!hasAnySchede) {
                        OmniFitPillButton(
                            text = "+ Crea prima scheda",
                            onClick = onNewScheda,
                            primary = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                        )
                    }
                }
            }
        }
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

    // 4. Le tue schede (Header with Search + bright lime circular "+" button always available)
    var searchOpenManual by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedSchedaId by remember { mutableStateOf<String?>(null) }

    val showSearch = hasAnySchede && (searchOpenManual || personalSchede.size >= 5 || searchQuery.isNotBlank())
    val activeSchedaId = (resolvedActiveProgram as? ResolvedActiveProgram.ActiveMesocycle)?.mesocycle?.id

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OmniFitSectionLabel("Le tue schede (${personalSchede.size})")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasAnySchede) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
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
                            contentDescription = "Cerca schede",
                            tint = if (showSearch) t.accentSoftFg else t.muted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(t.accent)
                        .clickable(onClick = onNewScheda),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nuova scheda",
                        tint = t.accentFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (hasAnySchede) {
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cerca per nome, giorno o esercizio...", color = t.muted, fontSize = 13.sp) },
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
            val filteredSchede = if (q.isBlank()) {
                personalSchede
            } else {
                personalSchede.filter { scheda ->
                    scheda.name.contains(q, ignoreCase = true) ||
                        scheda.splitName.contains(q, ignoreCase = true) ||
                        scheda.templateDays.any { d ->
                            d.name.contains(q, ignoreCase = true) ||
                                d.exercises.any { it.name.contains(q, ignoreCase = true) }
                        } ||
                        scheda.weeks.any { w ->
                            w.days.any { d ->
                                d.name.contains(q, ignoreCase = true) ||
                                    d.exercises.any { it.name.contains(q, ignoreCase = true) }
                            }
                        }
                }
            }

            if (filteredSchede.isEmpty()) {
                OmniFitCard(tonal = true) {
                    Text(
                        text = "Nessuna scheda trovata per \"$q\".",
                        color = t.muted,
                        fontSize = 12.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredSchede.forEach { scheda ->
                        val isActive = scheda.id == activeSchedaId
                        val isExpanded = expandedSchedaId == scheda.id
                        val currentWeek = scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }
                            ?: scheda.weeks.firstOrNull()
                        val daysCount = currentWeek?.days?.size ?: scheda.templateDays.size
                        val dayWord = if (daysCount == 1) "giorno" else "giorni"
                        val subtitle = if (scheda.hasWeeks) {
                            "${scheda.weeks.size} sett · $daysCount $dayWord · S${currentWeek?.weekNumber ?: 1}"
                        } else {
                            val totalSets = currentWeek?.days?.sumOf { d -> d.exercises.sumOf { it.setsCount } } ?: 0
                            "Scheda libera · $daysCount $dayWord · $totalSets serie"
                        }

                        CompactArchiveRowCard(
                            title = scheda.name,
                            subtitle = subtitle,
                            isActive = isActive,
                            isExpanded = isExpanded,
                            onToggleExpand = { expandedSchedaId = if (isExpanded) null else scheda.id }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OmniFitPillButton(
                                    text = "Vedi scheda",
                                    onClick = { onViewScheda(scheda) },
                                    primary = false,
                                    soft = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isActive) {
                                    OmniFitPillButton(
                                        text = "Disattiva",
                                        onClick = {
                                            onSetActiveProgram(null)
                                            expandedSchedaId = null
                                        },
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    OmniFitPillButton(
                                        text = "★ Rendi attiva",
                                        onClick = {
                                            onSetActiveProgram(ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, scheda.id))
                                            expandedSchedaId = null
                                        },
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OmniFitPillButton(
                                    text = "Modifica scheda",
                                    onClick = { onEditScheda(scheda) },
                                    primary = false,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteScheda(scheda) },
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

                            if (!isActive && currentWeek != null && currentWeek.days.isNotEmpty()) {
                                Text(
                                    text = if (scheda.hasWeeks) {
                                        "Avvia giornata al volo (S${currentWeek.weekNumber}):"
                                    } else {
                                        "Avvia al volo:"
                                    },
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
                                            onClick = { onOpenSchedaDay(scheda, currentWeek.weekNumber, day) },
                                            primary = true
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
private fun ActiveSchedaHeroCard(
    active: ResolvedActiveProgram.ActiveMesocycle,
    onSelectWeek: (Int) -> Unit,
    onViewScheda: () -> Unit,
    onOpenDay: (Int, WorkoutDayTemplate) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val scheda = active.mesocycle
    val currentWeek = active.currentWeek
    val days = currentWeek?.days.orEmpty()
    val dayWord = if (days.size == 1) "giorno" else "giorni"
    val suggestedDayId = active.nextSuggestedDay?.id ?: days.firstOrNull()?.id
    var selectedDayId by remember(scheda.id, currentWeek?.weekNumber, suggestedDayId) {
        mutableStateOf(suggestedDayId)
    }
    val selectedDay = days.firstOrNull { it.id == selectedDayId }
        ?: active.nextSuggestedDay
        ?: days.firstOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.5.dp, t.accent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            t.accent.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Compact header + single "Vedi" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = t.accentSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "★ ATTIVA",
                                color = t.accentSoftFg,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (scheda.hasWeeks) {
                                "S${currentWeek?.weekNumber ?: 1}/${scheda.weeks.size}" +
                                    if (currentWeek?.isDeload == true) " · Scarico" else " · ${days.size} gg/sett"
                            } else {
                                "Libera · ${days.size} $dayWord"
                            },
                            color = t.muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = scheda.name,
                        color = t.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OmniFitPillButton(
                    text = "Vedi",
                    onClick = onViewScheda,
                    primary = false,
                    soft = true
                )
            }

            // Row 2: Slim week selector chips (only when multi-week)
            if (scheda.hasWeeks && scheda.weeks.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scheda.weeks.forEach { wk ->
                        val isSelectedWeek = wk.weekNumber == currentWeek?.weekNumber
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(t.buttonRadius))
                                .clickable { onSelectWeek(wk.weekNumber) },
                            shape = RoundedCornerShape(t.buttonRadius),
                            color = if (isSelectedWeek) t.accent else t.surface2,
                            border = if (isSelectedWeek) null else BorderStroke(1.dp, t.border)
                        ) {
                            Text(
                                text = "S${wk.weekNumber}" + if (wk.isDeload) " · Scarico" else "",
                                color = if (isSelectedWeek) t.accentFg else t.muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Row 3: Slim day selector chips (only when >1 day)
            if (days.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEach { day ->
                        val isSelected = day.id == selectedDay?.id
                        val isSuggested = day.id == suggestedDayId
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(t.buttonRadius))
                                .clickable { selectedDayId = day.id },
                            shape = RoundedCornerShape(t.buttonRadius),
                            color = if (isSelected) t.accentSoft else t.surface2,
                            border = BorderStroke(1.dp, if (isSelected) t.accent else t.border)
                        ) {
                            Text(
                                text = (if (isSuggested) "• " else "") + day.name,
                                color = if (isSelected) t.accentSoftFg else t.muted,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Row 4: Single primary launch button
            if (currentWeek != null && selectedDay != null) {
                val selSets = selectedDay.exercises.sumOf { it.setsCount }
                OmniFitPillButton(
                    text = "▶ Inizia ${selectedDay.name} (${selectedDay.exercises.size} es. · $selSets serie)",
                    onClick = { onOpenDay(currentWeek.weekNumber, selectedDay) },
                    primary = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Nessuna giornata configurata.",
                    color = t.muted,
                    fontSize = 12.sp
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
                                    text = "★ Attiva",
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
private fun CoachMesocycleCard(
    meso: Mesocycle,
    onViewScheda: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onOpenDay: (Int, WorkoutDayTemplate) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val selectedWeek = meso.weeks.firstOrNull { it.weekNumber == meso.selectedWeek } ?: meso.weeks.firstOrNull()

    OmniFitCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(meso.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "${meso.weeks.size} sett · ${meso.splitName}" +
                    if (meso.deloadLastWeek) " · Scarico finale" else "",
                color = t.muted,
                fontSize = 12.sp
            )
        }

        OmniFitPillButton(
            text = "Vedi scheda completa",
            onClick = onViewScheda,
            primary = false,
            soft = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (meso.hasWeeks && meso.weeks.isNotEmpty()) {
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
    val weekDates = (0..6).map { offset -> monday.minus(-offset, DateTimeUnit.DAY) }
    val weekDateSet = weekDates.toSet()

    val trainedDates = logs.map {
        Instant.fromEpochMilliseconds(it.completedAtEpochMs).toLocalDateTime(tz).date
    }.toSet()
    val sessionsThisWeek = logs.count {
        Instant.fromEpochMilliseconds(it.completedAtEpochMs).toLocalDateTime(tz).date in weekDateSet
    }
    val labels = listOf("L", "M", "M", "G", "V", "S", "D")

    OmniFitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OmniFitSectionLabel("Ritmo settimana")
            Surface(
                color = if (sessionsThisWeek > 0) t.accentSoft else t.surface2,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(
                    1.dp,
                    if (sessionsThisWeek > 0) t.accent.copy(alpha = 0.5f) else t.border
                )
            ) {
                val sedutaWord = if (sessionsThisWeek == 1) "seduta" else "sedute"
                Text(
                    text = "$sessionsThisWeek $sedutaWord",
                    color = if (sessionsThisWeek > 0) t.accentSoftFg else t.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { offset, letter ->
                val date = weekDates[offset]
                val isDone = date in trainedDates
                val isToday = date == today
                val isFuture = offset > dayOfWeekIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = letter,
                        color = if (isToday) t.accent else t.muted,
                        fontSize = 11.sp,
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDone -> t.accent
                                    isToday -> t.accentSoft
                                    else -> t.surface2
                                }
                            )
                            .border(
                                width = if (isToday && !isDone) 2.dp else 1.dp,
                                color = when {
                                    isDone -> t.accent
                                    isToday -> t.accent
                                    else -> t.border
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDone) "✓" else "${date.dayOfMonth}",
                            color = when {
                                isDone -> t.accentFg
                                isToday -> t.accentSoftFg
                                isFuture -> t.muted.copy(alpha = 0.65f)
                                else -> t.muted
                            },
                            fontSize = if (isDone) 14.sp else 12.sp,
                            fontWeight = if (isDone || isToday) FontWeight.ExtraBold else FontWeight.SemiBold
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
