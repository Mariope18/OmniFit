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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
    onOpenCalendar: () -> Unit,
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
            WeeklyRhythmCard(logs = logs, onClick = onOpenCalendar)
        } else {
            // PERSONAL MODE — Home: Ritmo Settimana -> Scheda Attiva -> Le tue schede (+ & Cerca)
            PersonalOggiContent(
                profile = profile,
                personalSchede = personalSchede,
                coachMesocycles = coachMesocycles,
                coachTemplates = coachTemplates,
                resolvedActiveProgram = resolvedActiveProgram,
                logs = logs,
                onOpenCalendar = onOpenCalendar,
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
    onOpenCalendar: () -> Unit,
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

    // 1. Compact Header: discreet date above dynamic user greeting (no redundant "Home" title)
    val tz = TimeZone.currentSystemDefault()
    val todayDate = Clock.System.now().toLocalDateTime(tz).date
    val weekdayIt = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom").getOrElse(todayDate.dayOfWeek.ordinal) { "" }
    val monthIt = listOf("Gen", "Feb", "Mar", "Apr", "Mag", "Giu", "Lug", "Ago", "Set", "Ott", "Nov", "Dic").getOrElse(todayDate.monthNumber - 1) { "" }
    val cleanName = profile.displayName.trim()
    val greetingTitle = if (cleanName.isNotBlank()) "Ciao $cleanName" else "Bentornato"
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = "$weekdayIt ${todayDate.dayOfMonth} $monthIt",
            color = t.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = greetingTitle,
            color = t.text,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    // 2. First Card: Clickable Ritmo Settimana (opens workout history calendar)
    WeeklyRhythmCard(logs = logs, onClick = onOpenCalendar)

    // 3. Second Card: Scheda Attiva (Hero Card — the ONLY card with the lime border)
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
                border = BorderStroke(1.dp, t.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OmniFitSectionLabel("Scheda attiva")
                    Text("Nessuna scheda attiva", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (hasAnySchede) {
                            "Espandi una scheda in \"Le tue schede\" qui sotto o usa il menu (⋮) per renderla attiva."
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
            color = t.surface2,
            border = BorderStroke(1.dp, t.border)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = t.text, modifier = Modifier.size(15.dp))
                Text(
                    text = "  Duplica da scheda Coach",
                    color = t.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // 4. Le tue schede (Header with Search + primary lime circular "+" button)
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
                            .background(if (showSearch) t.surface3 else t.surface2)
                            .border(
                                1.dp,
                                if (showSearch) t.text.copy(alpha = 0.55f) else t.border,
                                CircleShape
                            )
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
                            tint = if (showSearch) t.text else t.muted,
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
                        focusedBorderColor = t.text.copy(alpha = 0.6f),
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
                            onToggleExpand = { expandedSchedaId = if (isExpanded) null else scheda.id },
                            onToggleActive = {
                                if (isActive) {
                                    onSetActiveProgram(null)
                                } else {
                                    onSetActiveProgram(ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, scheda.id))
                                }
                                expandedSchedaId = null
                            },
                            onDelete = { onDeleteScheda(scheda) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isActive) {
                                    OmniFitPillButton(
                                        text = "★ Attiva",
                                        onClick = {
                                            onSetActiveProgram(ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, scheda.id))
                                            expandedSchedaId = null
                                        },
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OmniFitPillButton(
                                    text = if (isActive) "Vedi scheda" else "Vedi",
                                    onClick = { onViewScheda(scheda) },
                                    primary = false,
                                    modifier = Modifier.weight(1f)
                                )
                                OmniFitPillButton(
                                    text = "Modifica",
                                    onClick = { onEditScheda(scheda) },
                                    primary = false,
                                    modifier = Modifier.weight(1f)
                                )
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
        border = BorderStroke(1.5.dp, t.accent.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            t.accent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Compact header + dark neutral "Vedi" button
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
                            shape = RoundedCornerShape(999.dp)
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
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OmniFitPillButton(
                    text = "Vedi",
                    onClick = onViewScheda,
                    primary = false
                )
            }

            // Row 2: Unified week selector chips (only when multi-week)
            if (scheda.hasWeeks && scheda.weeks.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scheda.weeks.forEach { wk ->
                        HeroSelectorChip(
                            text = "S${wk.weekNumber}" + if (wk.isDeload) " · Scarico" else "",
                            selected = wk.weekNumber == currentWeek?.weekNumber,
                            onClick = { onSelectWeek(wk.weekNumber) }
                        )
                    }
                }
            }

            // Row 3: Unified day selector chips (only when >1 day)
            if (days.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEach { day ->
                        HeroSelectorChip(
                            text = day.name,
                            selected = day.id == selectedDay?.id,
                            onClick = { selectedDayId = day.id }
                        )
                    }
                }
            }

            // Row 4: Clean summary line + direct primary CTA button
            if (currentWeek != null && selectedDay != null) {
                val exCount = selectedDay.exercises.size
                val exWord = if (exCount == 1) "esercizio" else "esercizi"
                val selSets = selectedDay.exercises.sumOf { it.setsCount }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "$exCount $exWord · $selSets serie",
                        color = t.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OmniFitPillButton(
                        text = "▶ Inizia ${selectedDay.name}",
                        onClick = { onOpenDay(currentWeek.weekNumber, selectedDay) },
                        primary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
private fun HeroSelectorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(t.buttonRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.buttonRadius),
        color = if (selected) t.surface3 else t.surface2.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.25.dp else 1.dp,
            color = if (selected) t.text.copy(alpha = 0.72f) else t.border
        )
    ) {
        Text(
            text = text,
            color = if (selected) t.text else t.muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CompactArchiveRowCard(
    title: String,
    subtitle: String,
    isActive: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val t = LocalOmniFitTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.dp, t.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Altre opzioni scheda",
                                tint = t.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = t.surface2
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isActive) "Disattiva scheda" else "★ Rendi attiva",
                                        color = t.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onToggleActive()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Elimina scheda",
                                        color = t.err,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = t.err,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                }
                            )
                        }
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Chiudi" else "Espandi",
                        tint = t.muted,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    HeroSelectorChip(
                        text = "S${wk.weekNumber}" + if (wk.isDeload) " · Scarico" else "",
                        selected = wk.weekNumber == selectedWeek?.weekNumber,
                        onClick = { onSelectWeek(wk.weekNumber) }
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
    onClick: () -> Unit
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(t.cardRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = t.surface),
        border = BorderStroke(1.dp, t.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OmniFitSectionLabel("Ritmo settimana")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = t.surface2,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, t.border)
                    ) {
                        val sedutaWord = if (sessionsThisWeek == 1) "seduta" else "sedute"
                        Text(
                            text = "$sessionsThisWeek $sedutaWord",
                            color = if (sessionsThisWeek > 0) t.text else t.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Apri storico calendario",
                        tint = t.muted,
                        modifier = Modifier.size(18.dp)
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
                            color = if (isToday) t.text else t.muted,
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        )
                        Box(
                            modifier = Modifier
                                .size(33.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDone -> t.accentSoft
                                        isToday -> t.surface3
                                        else -> t.surface2
                                    }
                                )
                                .border(
                                    width = if (isToday && !isDone) 1.5.dp else 1.dp,
                                    color = when {
                                        isDone -> t.accent.copy(alpha = 0.55f)
                                        isToday -> t.text.copy(alpha = 0.72f)
                                        else -> t.border
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isDone) "✓" else "${date.dayOfMonth}",
                                color = when {
                                    isDone -> t.accentSoftFg
                                    isToday -> t.text
                                    isFuture -> t.muted.copy(alpha = 0.6f)
                                    else -> t.muted
                                },
                                fontSize = if (isDone) 13.sp else 12.sp,
                                fontWeight = if (isDone || isToday) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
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
