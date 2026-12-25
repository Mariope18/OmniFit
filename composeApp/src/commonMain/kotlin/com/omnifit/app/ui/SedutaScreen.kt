package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.ui.components.KeypadField
import com.omnifit.app.ui.components.QuickKeypadDialog
import com.omnifit.app.ui.components.fmtClock
import com.omnifit.app.ui.components.fmtIt
import com.omnifit.app.ui.components.fmtRestLabel
import com.omnifit.app.ui.components.fmtShortDateIt
import com.omnifit.app.ui.components.programExerciseFromCatalog
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.ExerciseHistoryResolver
import com.omnifit.shared.domain.OneRmCalculator
import com.omnifit.shared.domain.ResolvedActiveProgram
import com.omnifit.shared.domain.SessionStopwatch
import com.omnifit.shared.domain.SessionStructureComparator
import com.omnifit.shared.model.ActiveExerciseDraft
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveSetDraft
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.LoggedExercise
import com.omnifit.shared.model.LoggedSet
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

private data class KeypadTarget(
    val exerciseIndex: Int,
    val setNumber: Int,
    val field: KeypadField
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SedutaScreen(
    profile: UserProfile,
    preferences: UserPreferences,
    draft: ActiveSessionDraft?,
    resolvedActiveProgram: ResolvedActiveProgram?,
    personalSchede: List<Mesocycle>,
    catalog: List<CatalogExercise>,
    logs: List<WorkoutSessionLog>,
    onDraftChange: (ActiveSessionDraft) -> Unit,
    onPersistStructureToBase: (ActiveSessionDraft) -> Unit,
    onFinishAndSave: (WorkoutSessionLog) -> Unit,
    onResetDraft: () -> Unit,
    onStartFromActiveSingle: (WorkoutDayTemplate) -> Unit,
    onStartFromActiveMesoDay: (Mesocycle, Int, WorkoutDayTemplate) -> Unit,
    onNewScheda: () -> Unit,
    onGoToOggi: () -> Unit,
    onSetChecked: (restSec: Int, exerciseName: String, isSupersetStep: Boolean) -> Unit,
    onHoldTimerCompleted: () -> Unit,
    onToggleDiaryAlwaysOpen: (Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val isCoachMode = profile.coachEnabled && profile.activeMode == AppMode.COACH

    // No open draft: if an Active Personal Scheda is set, propose 1-tap launch right here
    if (draft == null) {
        if (!isCoachMode && resolvedActiveProgram != null) {
            OmniFitCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = t.accentSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "★ SCHEDA ATTIVA PRONTA",
                            color = t.accentSoftFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    when (resolvedActiveProgram) {
                        is ResolvedActiveProgram.ActiveSingle -> {
                            val tpl = resolvedActiveProgram.template
                            val totalSets = tpl.exercises.sumOf { it.setsCount }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(tpl.name, color = t.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "${tpl.exercises.size} esercizi · $totalSets serie" +
                                        if (tpl.warmupNote.isNotBlank()) " · Risc.: ${tpl.warmupNote}" else "",
                                    color = t.muted,
                                    fontSize = 12.sp
                                )
                            }
                            OmniFitPillButton(
                                text = "Inizia ${tpl.name}",
                                onClick = { onStartFromActiveSingle(tpl) },
                                primary = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is ResolvedActiveProgram.ActiveMesocycle -> {
                            val scheda = resolvedActiveProgram.mesocycle
                            val week = resolvedActiveProgram.currentWeek
                            val nextDay = resolvedActiveProgram.nextSuggestedDay
                            val daysCount = week?.days?.size ?: 0
                            val dayWord = if (daysCount == 1) "giorno" else "giorni"
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(scheda.name, color = t.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = if (scheda.hasWeeks) {
                                        "Settimana ${week?.weekNumber ?: 1} di ${scheda.weeks.size}" +
                                            if (week?.isDeload == true) " · Scarico" else " · $daysCount $dayWord/sett"
                                    } else {
                                        "Scheda libera · $daysCount $dayWord"
                                    },
                                    color = t.muted,
                                    fontSize = 12.sp
                                )
                            }
                            if (week != null && nextDay != null) {
                                val nextSets = nextDay.exercises.sumOf { it.setsCount }
                                Surface(
                                    shape = RoundedCornerShape(t.inputRadius),
                                    color = t.surface2,
                                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (daysCount > 1) {
                                            Text("PROSSIMA GIORNATA CONSIGLIATA", color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(nextDay.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${nextDay.exercises.size} esercizi · $nextSets serie",
                                            color = t.muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                OmniFitPillButton(
                                    text = "Inizia ${nextDay.name}",
                                    onClick = { onStartFromActiveMesoDay(scheda, week.weekNumber, nextDay) },
                                    primary = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val otherDays = week.days.filter { it.id != nextDay.id }
                                if (otherDays.isNotEmpty()) {
                                    Text("Oppure apri un'altra giornata:", color = t.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        otherDays.forEach { other ->
                                            OmniFitPillButton(
                                                text = other.name,
                                                onClick = { onStartFromActiveMesoDay(scheda, week.weekNumber, other) },
                                                primary = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OmniFitPillButton(
                        text = "Cambia scheda in Oggi",
                        onClick = onGoToOggi,
                        primary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            return
        }

        // True empty state in Personale when no schede AND no draft
        val hasPersonal = personalSchede.isNotEmpty()
        OmniFitCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(t.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = t.muted, modifier = Modifier.size(28.dp))
                }
                Text("Nessuna seduta attiva", color = t.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = when {
                        isCoachMode -> "Apri una seduta del tuo Coach dalla schermata Oggi."
                        !hasPersonal -> "Non hai nessuna scheda in modalità Personale. Creane una nuova per iniziare (nessun fallback su Coach)."
                        else -> "Scegli una scheda o imposta una Scheda Attiva da Oggi per averla subito pronta qui."
                    },
                    color = t.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                if (!isCoachMode && !hasPersonal) {
                    OmniFitPillButton(
                        text = "+ Nuova Scheda",
                        onClick = onNewScheda,
                        primary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OmniFitPillButton(
                    text = "Vai a Oggi",
                    onClick = onGoToOggi,
                    primary = false,
                    soft = hasPersonal || isCoachMode,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    val isPt = draft.source == WorkoutSource.COACH
    val isTimerRunning = SessionStopwatch.isRunning(draft)
    val hasTimerStarted = SessionStopwatch.hasStarted(draft)

    var nowEpochMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(isTimerRunning, draft.timerRunningSinceEpochMs) {
        nowEpochMs = Clock.System.now().toEpochMilliseconds()
        while (isTimerRunning) {
            delay(1000)
            nowEpochMs = Clock.System.now().toEpochMilliseconds()
        }
    }
    val elapsedSec = SessionStopwatch.currentElapsedSec(draft, nowEpochMs)

    var keypadTarget by remember { mutableStateOf<KeypadTarget?>(null) }
    var showAddLiveDialog by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var resumeTimerOnSummaryCancel by remember { mutableStateOf(false) }
    var confirmResetArmed by remember { mutableStateOf(false) }
    var structureDismissed by remember { mutableStateOf(false) }

    val expandedDiaries = remember { mutableStateMapOf<String, Boolean>() }
    val todayNoteOpen = remember { mutableStateMapOf<String, Boolean>() }
    val fixedNoteOpen = remember { mutableStateMapOf<String, Boolean>() }

    val baseExercises = remember(draft.ref, personalSchede) {
        SessionStructureComparator.resolveBaseExercises(draft.ref, personalSchede)
    }
    val hasStructureDiff = remember(draft.exercises, baseExercises, draft.structureModified) {
        SessionStructureComparator.hasStructuralChanges(draft, baseExercises)
    }
    LaunchedEffect(hasStructureDiff) {
        if (!hasStructureDiff) {
            structureDismissed = false
            if (draft.structureModified) {
                onDraftChange(draft.copy(structureModified = false))
            }
        }
    }

    // Inline isometric hold timer state
    var holdExId by remember { mutableStateOf<String?>(null) }
    var holdRemainingSec by remember { mutableIntStateOf(0) }
    var holdTargetSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(holdExId) {
        val activeExId = holdExId ?: return@LaunchedEffect
        while (holdExId == activeExId && holdRemainingSec > 0) {
            delay(1000)
            holdRemainingSec -= 1
        }
        if (holdExId == activeExId && holdRemainingSec <= 0) {
            onHoldTimerCompleted()
            onMessage("Tenuta completata! ($holdTargetSec s)")
            holdExId = null
        }
    }

    val totalSets = draft.exercises.sumOf { it.sets.size }
    val doneSets = draft.exercises.sumOf { ex -> ex.sets.count { it.completed } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Session Header with explicit Stopwatch Start / Pause / Resume control
        OmniFitCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(draft.title, color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "Serie $doneSets/$totalSets · Tempo ${fmtClock(elapsedSec)}" +
                            if (!hasTimerStarted) " (pronto)" else if (!isTimerRunning) " (in pausa)" else "",
                        color = t.muted,
                        fontSize = 12.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Diario", color = t.muted, fontSize = 11.sp)
                    Switch(
                        checked = preferences.diaryAlwaysOpen,
                        onCheckedChange = onToggleDiaryAlwaysOpen,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = t.accentFg,
                            checkedTrackColor = t.accent,
                            uncheckedThumbColor = t.muted,
                            uncheckedTrackColor = t.surface2
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OmniFitPillButton(
                    text = when {
                        isTimerRunning -> "⏸ Pausa"
                        hasTimerStarted -> "▶ Riprendi"
                        else -> "▶ Avvia seduta"
                    },
                    onClick = {
                        val now = Clock.System.now().toEpochMilliseconds()
                        nowEpochMs = now
                        val nextDraft = if (isTimerRunning) {
                            SessionStopwatch.pause(draft, now)
                        } else {
                            SessionStopwatch.startOrResume(draft, now)
                        }
                        onDraftChange(nextDraft)
                    },
                    primary = !isTimerRunning,
                    soft = isTimerRunning
                )
                Text(
                    text = fmtClock(elapsedSec),
                    color = if (isTimerRunning) t.accent else t.muted,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            LinearProgressIndicator(
                progress = { if (totalSets > 0) doneSets.toFloat() / totalSets.toFloat() else 0f },
                color = t.accent,
                trackColor = t.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        // Exercises
        draft.exercises.forEachIndexed { exIdx, exDraft ->
            val ex = exDraft.programExercise
            val prevSuperset = exIdx > 0 && draft.exercises[exIdx - 1].programExercise.supersetWithNext
            val nextSuperset = exIdx < draft.exercises.lastIndex && ex.supersetWithNext
            val inSuperset = prevSuperset || nextSuperset

            val diaryRows = remember(ex.catalogId, ex.name, logs, draft.ref.mesocycleId, draft.ref.singleTemplateId) {
                ExerciseHistoryResolver.diaryForExercise(
                    catalogId = ex.catalogId,
                    name = ex.name,
                    logs = logs,
                    mesocycleIdFilter = draft.ref.mesocycleId,
                    workoutDayIdFilter = if (draft.ref.mesocycleId == null) draft.ref.singleTemplateId else null
                )
            }
            val isDiaryOpen = preferences.diaryAlwaysOpen || (expandedDiaries[ex.id] ?: false)
            val isTodayNoteVisible = (todayNoteOpen[ex.id] ?: false) || exDraft.todayNote.isNotBlank()
            val isFixedNoteEditing = fixedNoteOpen[ex.id] ?: false
            val holdTarget = ex.targetSec ?: Regex("^\\d+").find(ex.repsSpec)?.value?.toIntOrNull() ?: 45
            val holdActive = holdExId == ex.id

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (nextSuperset && !prevSuperset) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "SUPERSET",
                                color = t.accentSoftFg,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text("Esegui di fila prima del recupero", color = t.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (prevSuperset) {
                    Text("↳ Subito dopo senza recupero", color = t.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    if (inSuperset) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .heightIn(min = 120.dp)
                                .background(t.accent, RoundedCornerShape(2.dp))
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (inSuperset) 8.dp else 0.dp),
                        shape = RoundedCornerShape(t.cardRadius),
                        color = t.surface,
                        border = BorderStroke(1.dp, if (inSuperset) t.accent else t.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Title row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(t.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${exIdx + 1}", color = t.accentSoftFg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(ex.name, color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                if (!isPt) {
                                    IconButton(
                                        onClick = {
                                            if (draft.exercises.size <= 1) {
                                                onMessage("Tieni almeno un esercizio nella seduta.")
                                                return@IconButton
                                            }
                                            val nextList = draft.exercises.filterIndexed { i, _ -> i != exIdx }
                                                .mapIndexed { i, item ->
                                                    if (i == draft.exercises.size - 2) {
                                                        item.copy(programExercise = item.programExercise.copy(supersetWithNext = false))
                                                    } else item
                                                }
                                            onDraftChange(draft.copy(exercises = nextList, structureModified = true))
                                            structureDismissed = false
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi", tint = t.err, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            // First-line high-contrast prescription pills (Sets×Reps, RIR/RPE, Rest, Tempo, BW, Target, + Nota fissa)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val liveSets = exDraft.sets.size.coerceAtLeast(1)
                                val rawSpec = ex.repsSpec.ifBlank { if (ex.isTimed) "${holdTarget}s" else "10" }
                                val setsRepsLabel = if (rawSpec.contains('/')) {
                                    "$liveSets serie ($rawSpec)"
                                } else {
                                    "$liveSets × $rawSpec"
                                }
                                SedutaPrescriptionPill(text = setsRepsLabel, primaryAccent = true)

                                val effectiveTargetRir = ex.rirTarget
                                    ?: exDraft.sets.firstOrNull()?.prevRir
                                    ?: exDraft.sets.firstOrNull()?.rir
                                    ?: 2.0
                                val dispEffort = EffortScaleConverter.toDisplayValue(effectiveTargetRir, preferences.effortScale)
                                val formattedEffort = EffortScaleConverter.formatEffortNumber(dispEffort)
                                SedutaPrescriptionPill(
                                    text = "${preferences.effortScale.name} $formattedEffort",
                                    subtleAccentBorder = true
                                )

                                if (ex.restSec > 0) {
                                    SedutaPrescriptionPill(text = "Rec ${fmtRestLabel(ex.restSec)}")
                                }

                                if (ex.isBodyweight) {
                                    SedutaPrescriptionPill(text = "BW")
                                }

                                if (ex.isUnilateral) {
                                    SedutaPrescriptionPill(text = "Dx/Sx")
                                }

                                ex.tempo?.takeIf { it.isNotBlank() }?.let { tempo ->
                                    SedutaPrescriptionPill(text = "Tempo ${tempo.trim()}")
                                }

                                if (isPt && !ex.ptTargetLabel.isNullOrBlank()) {
                                    SedutaPrescriptionPill(text = "Target ${ex.ptTargetLabel!!.trim()}", primaryAccent = true)
                                }

                                if (!isPt && ex.fixedNote.isBlank() && !isFixedNoteEditing) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { fixedNoteOpen[ex.id] = true },
                                        shape = RoundedCornerShape(999.dp),
                                        color = t.surface2,
                                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "+ Nota fissa",
                                            color = t.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Note Level 2: Fixed technical note (prominent right below prescription pills)
                            if (isPt) {
                                if (ex.fixedNote.isNotBlank()) {
                                    Surface(
                                        color = t.accentSoft.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(t.inputRadius),
                                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "NOTA FISSA COACH",
                                                color = t.accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                            Text(
                                                text = ex.fixedNote.trim(),
                                                color = t.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            } else if (isFixedNoteEditing) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = t.surface2, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = "Nota fissa esercizio",
                                                color = t.muted,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Chiudi",
                                            color = t.muted,
                                            fontSize = 11.sp,
                                            modifier = Modifier.clickable { fixedNoteOpen[ex.id] = false }
                                        )
                                    }
                                    OutlinedTextField(
                                        value = ex.fixedNote,
                                        onValueChange = { raw ->
                                            val nextList = draft.exercises.mapIndexed { i, item ->
                                                if (i == exIdx) item.copy(programExercise = item.programExercise.copy(fixedNote = raw))
                                                else item
                                            }
                                            onDraftChange(draft.copy(exercises = nextList))
                                        },
                                        placeholder = { Text("Es. Fermo al petto 1s, scapole addotte", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(t.inputRadius),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = t.accent,
                                            unfocusedBorderColor = t.border,
                                            focusedTextColor = t.text,
                                            unfocusedTextColor = t.text,
                                            focusedContainerColor = t.surface2,
                                            unfocusedContainerColor = t.surface2
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else if (ex.fixedNote.isNotBlank()) {
                                Surface(
                                    color = t.accentSoft.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(t.inputRadius),
                                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(t.inputRadius))
                                        .clickable { fixedNoteOpen[ex.id] = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "NOTA FISSA",
                                                color = t.accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                            Text(
                                                text = ex.fixedNote.trim(),
                                                color = t.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 18.sp
                                            )
                                        }
                                        Text(
                                            text = "Modifica",
                                            color = t.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Inline Chronological Diary (strictly scoped to current Scheda)
                            if (diaryRows.isNotEmpty()) {
                                val firstRow = diaryRows.first()
                                val lastRow = diaryRows.last()
                                val deltaKg = if (!ex.isBodyweight && !ex.isTimed && firstRow.maxWeightKg != null && lastRow.maxWeightKg != null) {
                                    lastRow.maxWeightKg!! - firstRow.maxWeightKg!!
                                } else null

                                Surface(
                                    shape = RoundedCornerShape(t.inputRadius),
                                    color = t.surface2,
                                    border = BorderStroke(1.dp, t.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Diario scheda", color = t.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (isDiaryOpen) "Comprimi" else "Vedi tutte (${diaryRows.size})",
                                                color = t.accent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable {
                                                    if (preferences.diaryAlwaysOpen) {
                                                        onToggleDiaryAlwaysOpen(false)
                                                        expandedDiaries[ex.id] = false
                                                    } else {
                                                        expandedDiaries[ex.id] = !(expandedDiaries[ex.id] ?: false)
                                                    }
                                                }
                                            )
                                        }

                                        if (!isDiaryOpen) {
                                            DiarySummaryLine("Inizio (${fmtShortDateIt(firstRow.completedAtEpochMs)})", firstRow, ex.isBodyweight, t.muted)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Ultima (${fmtShortDateIt(lastRow.completedAtEpochMs)})", color = t.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                val valText = if (ex.isBodyweight || lastRow.maxWeightKg == null) {
                                                    lastRow.repsSummary
                                                } else {
                                                    "${fmtIt(lastRow.maxWeightKg!!, 2)} kg × ${lastRow.repsSummary}"
                                                }
                                                val deltaStr = if (deltaKg != null && deltaKg != 0.0) {
                                                    " (${if (deltaKg > 0) "+" else ""}${fmtIt(deltaKg, 1)} kg)"
                                                } else ""
                                                Text(valText + deltaStr, color = if (deltaKg != null && deltaKg > 0) t.ok else t.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (lastRow.todayNote.isNotBlank()) {
                                                Text("\"${lastRow.todayNote}\"", color = t.accent, fontSize = 11.sp, fontStyle = FontStyle.Italic)
                                            }
                                        } else {
                                            diaryRows.forEachIndexed { idx, row ->
                                                val isLatest = idx == diaryRows.lastIndex
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "${row.weekNumber?.let { "S$it · " } ?: ""}${fmtShortDateIt(row.completedAtEpochMs)}",
                                                            color = if (isLatest) t.text else t.muted,
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        val rirDisp = row.representativeRir?.let {
                                                            val d = EffortScaleConverter.toDisplayValue(it, preferences.effortScale)
                                                            " @${EffortScaleConverter.formatEffortNumber(d)}"
                                                        }.orEmpty()
                                                        val valStr = if (ex.isBodyweight || row.maxWeightKg == null) {
                                                            row.repsSummary + rirDisp
                                                        } else {
                                                            "${fmtIt(row.maxWeightKg!!, 2)} kg × ${row.repsSummary}$rirDisp"
                                                        }
                                                        Text(
                                                            text = valStr,
                                                            color = if (isLatest) t.text else t.muted,
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    }
                                                    if (row.todayNote.isNotBlank()) {
                                                        Text(
                                                            text = "↳ \"${row.todayNote}\"",
                                                            color = t.accent,
                                                            fontSize = 11.sp,
                                                            fontStyle = FontStyle.Italic
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Inline Isometric Hold Countdown Stopwatch
                            if (ex.isTimed) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(t.buttonRadius))
                                        .clickable {
                                            if (holdActive) {
                                                val doneSec = (holdTargetSec - holdRemainingSec).coerceAtLeast(1)
                                                val firstPending = exDraft.sets.firstOrNull { !it.completed }
                                                if (firstPending != null) {
                                                    val nextSets = exDraft.sets.map { s ->
                                                        if (s.setNumber == firstPending.setNumber) s.copy(reps = doneSec) else s
                                                    }
                                                    val nextList = draft.exercises.mapIndexed { i, item ->
                                                        if (i == exIdx) item.copy(sets = nextSets) else item
                                                    }
                                                    onDraftChange(draft.copy(exercises = nextList))
                                                }
                                                holdExId = null
                                            } else {
                                                holdExId = ex.id
                                                holdTargetSec = holdTarget
                                                holdRemainingSec = holdTarget
                                            }
                                        },
                                    shape = RoundedCornerShape(t.buttonRadius),
                                    color = if (holdActive) t.accent else t.accentSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (holdActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = if (holdActive) t.accentFg else t.accentSoftFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (holdActive) " Stop · ${fmtClock(holdRemainingSec)}" else " Cronometro ${holdTarget}s",
                                            color = if (holdActive) t.accentFg else t.accentSoftFg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Sets table header
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#", color = t.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                                if (!ex.isBodyweight) {
                                    Text("kg", color = t.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                                Text(if (ex.isTimed) "sec" else "reps", color = t.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text(preferences.effortScale.name, color = t.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text("OK", color = t.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(38.dp))
                                if (!isPt) Box(Modifier.width(24.dp))
                            }

                            // Set rows
                            exDraft.sets.forEach { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(t.inputRadius))
                                        .background(if (s.completed) t.okBg else Color.Transparent)
                                        .padding(horizontal = 2.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${s.setNumber}",
                                        color = if (s.completed) t.ok else t.muted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(22.dp)
                                    )
                                    if (!ex.isBodyweight) {
                                        ValueCell(
                                            actualText = s.weightKg?.let { fmtIt(it, 2) },
                                            placeholderText = s.prevWeightKg?.let { fmtIt(it, 2) },
                                            onClick = { keypadTarget = KeypadTarget(exIdx, s.setNumber, KeypadField.KG) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    ValueCell(
                                        actualText = s.reps?.let { if (ex.isTimed) "${it}s" else "$it" },
                                        placeholderText = s.prevReps?.let { if (ex.isTimed) "${it}s" else "$it" },
                                        onClick = {
                                            keypadTarget = KeypadTarget(
                                                exIdx,
                                                s.setNumber,
                                                if (ex.isTimed) KeypadField.SECONDS else KeypadField.REPS
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ValueCell(
                                        actualText = s.rir?.let {
                                            EffortScaleConverter.formatEffortNumber(
                                                EffortScaleConverter.toDisplayValue(it, preferences.effortScale)
                                            )
                                        },
                                        placeholderText = s.prevRir?.let {
                                            EffortScaleConverter.formatEffortNumber(
                                                EffortScaleConverter.toDisplayValue(it, preferences.effortScale)
                                            )
                                        },
                                        onClick = { keypadTarget = KeypadTarget(exIdx, s.setNumber, KeypadField.EFFORT) },
                                        modifier = Modifier.weight(1f)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (s.completed) t.ok else t.surface2)
                                            .border(
                                                width = if (s.completed) 0.dp else 1.5.dp,
                                                color = if (s.completed) t.ok else t.border,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                if (!s.completed) {
                                                    val nextKg = if (ex.isBodyweight) null else (s.weightKg ?: s.prevWeightKg)
                                                    val nextReps = s.reps ?: s.prevReps
                                                    val nextRir = s.rir ?: s.prevRir
                                                    if (nextReps == null || (!ex.isBodyweight && nextKg == null)) {
                                                        onMessage(if (ex.isTimed) "Inserisci i secondi svolti." else "Inserisci carico e ripetizioni.")
                                                        keypadTarget = KeypadTarget(
                                                            exIdx,
                                                            s.setNumber,
                                                            if (!ex.isBodyweight && nextKg == null) KeypadField.KG
                                                            else if (ex.isTimed) KeypadField.SECONDS
                                                            else KeypadField.REPS
                                                        )
                                                        return@clickable
                                                    }
                                                    val updatedSet = s.copy(weightKg = nextKg, reps = nextReps, rir = nextRir, completed = true)
                                                    val nextList = draft.exercises.mapIndexed { i, item ->
                                                        if (i == exIdx) item.copy(sets = item.sets.map { st -> if (st.setNumber == s.setNumber) updatedSet else st })
                                                        else item
                                                    }
                                                    val updatedDraft = draft.copy(exercises = nextList).let { d ->
                                                        if (!SessionStopwatch.hasStarted(d)) {
                                                            val now = Clock.System.now().toEpochMilliseconds()
                                                            nowEpochMs = now
                                                            SessionStopwatch.startOrResume(d, now)
                                                        } else d
                                                    }
                                                    onDraftChange(updatedDraft)
                                                    onSetChecked(ex.restSec, ex.name, ex.supersetWithNext)
                                                } else {
                                                    val nextList = draft.exercises.mapIndexed { i, item ->
                                                        if (i == exIdx) item.copy(sets = item.sets.map { st -> if (st.setNumber == s.setNumber) st.copy(completed = false) else st })
                                                        else item
                                                    }
                                                    onDraftChange(draft.copy(exercises = nextList))
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Completa serie ${s.setNumber}",
                                            tint = if (s.completed) Color.White else t.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (!isPt) {
                                        IconButton(
                                            onClick = {
                                                if (exDraft.sets.size <= 1) return@IconButton
                                                val nextSets = exDraft.sets
                                                    .filter { it.setNumber != s.setNumber }
                                                    .mapIndexed { idx, st -> st.copy(setNumber = idx + 1) }
                                                val nextList = draft.exercises.mapIndexed { i, item ->
                                                    if (i == exIdx) item.copy(sets = nextSets) else item
                                                }
                                                onDraftChange(draft.copy(exercises = nextList, structureModified = true))
                                                structureDismissed = false
                                            },
                                            enabled = exDraft.sets.size > 1,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Rimuovi serie",
                                                tint = if (exDraft.sets.size > 1) t.muted else t.muted.copy(alpha = 0.25f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (!isPt) {
                                OmniFitPillButton(
                                    text = "+ Aggiungi serie",
                                    onClick = {
                                        val last = exDraft.sets.lastOrNull()
                                        val newSet = ActiveSetDraft(
                                            setNumber = exDraft.sets.size + 1,
                                            rir = last?.rir ?: ex.rirTarget ?: last?.prevRir ?: 2.0,
                                            prevWeightKg = last?.weightKg ?: last?.prevWeightKg,
                                            prevReps = last?.reps ?: last?.prevReps,
                                            prevRir = last?.prevRir ?: ex.rirTarget
                                        )
                                        val nextList = draft.exercises.mapIndexed { i, item ->
                                            if (i == exIdx) item.copy(sets = item.sets + newSet) else item
                                        }
                                        onDraftChange(draft.copy(exercises = nextList, structureModified = true))
                                        structureDismissed = false
                                    },
                                    primary = false,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Note Level 3: Per-session exercise note ("Solo oggi" -> saved in Diary!)
                            HorizontalDivider(color = t.border, thickness = 1.dp)
                            if (isTodayNoteVisible) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = "Solo oggi (finisce nel diario)",
                                                color = t.accentSoftFg,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Chiudi",
                                            color = t.muted,
                                            fontSize = 11.sp,
                                            modifier = Modifier.clickable { todayNoteOpen[ex.id] = false }
                                        )
                                    }
                                    OutlinedTextField(
                                        value = exDraft.todayNote,
                                        onValueChange = { raw ->
                                            val nextList = draft.exercises.mapIndexed { i, item ->
                                                if (i == exIdx) item.copy(todayNote = raw) else item
                                            }
                                            onDraftChange(draft.copy(exercises = nextList))
                                        },
                                        placeholder = { Text("Es. Fatto poco perché ero di fretta", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(t.inputRadius),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = t.accent,
                                            unfocusedBorderColor = t.border,
                                            focusedTextColor = t.text,
                                            unfocusedTextColor = t.text,
                                            focusedContainerColor = t.surface2,
                                            unfocusedContainerColor = t.surface2
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Text(
                                    text = "+ Nota solo per oggi",
                                    color = t.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { todayNoteOpen[ex.id] = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isPt) {
            OmniFitPillButton(
                text = "+ Aggiungi esercizio al volo",
                onClick = { showAddLiveDialog = true },
                primary = false,
                soft = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!isPt && hasStructureDiff && !structureDismissed) {
            OmniFitCard {
                Text("Hai modificato la struttura della scheda", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OmniFitPillButton(
                        text = "Salva nella scheda base",
                        onClick = {
                            onPersistStructureToBase(draft)
                            onMessage("Struttura salvata nella scheda base!")
                        },
                        primary = true,
                        modifier = Modifier.weight(1f)
                    )
                    OmniFitPillButton(
                        text = "Solo per oggi",
                        onClick = {
                            structureDismissed = true
                            onMessage("Modifica mantenuta solo per oggi.")
                        },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom actions
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OmniFitPillButton(
                text = "Termina & Salva Seduta ($doneSets/$totalSets serie)",
                onClick = {
                    val wasRunning = SessionStopwatch.isRunning(draft)
                    resumeTimerOnSummaryCancel = wasRunning
                    if (wasRunning) {
                        val now = Clock.System.now().toEpochMilliseconds()
                        nowEpochMs = now
                        onDraftChange(SessionStopwatch.pause(draft, now))
                    }
                    showSummaryDialog = true
                },
                primary = true,
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.buttonRadius))
                    .clickable {
                        if (!confirmResetArmed) {
                            confirmResetArmed = true
                        } else {
                            confirmResetArmed = false
                            holdExId = null
                            onResetDraft()
                            onMessage("Seduta azzerata.")
                        }
                    },
                shape = RoundedCornerShape(t.buttonRadius),
                color = if (confirmResetArmed) t.errBg else t.surface2,
                border = BorderStroke(1.dp, if (confirmResetArmed) t.err else t.border)
            ) {
                Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (confirmResetArmed) "Conferma: Azzera serie di oggi" else "Azzera seduta",
                        color = if (confirmResetArmed) t.err else t.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Quick Keypad Dialog
    keypadTarget?.let { target ->
        val exDraft = draft.exercises.getOrNull(target.exerciseIndex)
        val setDraft = exDraft?.sets?.firstOrNull { it.setNumber == target.setNumber }
        if (exDraft != null && setDraft != null) {
            val initVal = when (target.field) {
                KeypadField.KG -> setDraft.weightKg
                KeypadField.REPS, KeypadField.SECONDS -> setDraft.reps?.toDouble()
                KeypadField.EFFORT -> setDraft.rir
            }
            val prevVal = when (target.field) {
                KeypadField.KG -> setDraft.prevWeightKg
                KeypadField.REPS, KeypadField.SECONDS -> setDraft.prevReps?.toDouble()
                KeypadField.EFFORT -> setDraft.prevRir
            }
            val fallbackDef = when (target.field) {
                KeypadField.KG -> 10.0
                KeypadField.REPS -> 8.0
                KeypadField.SECONDS -> (exDraft.programExercise.targetSec ?: 45).toDouble()
                KeypadField.EFFORT -> 2.0
            }

            QuickKeypadDialog(
                exerciseName = exDraft.programExercise.name,
                setNumber = setDraft.setNumber,
                field = target.field,
                effortScale = preferences.effortScale,
                initialValue = initVal,
                fallbackPlaceholder = prevVal,
                defaultValue = fallbackDef,
                onDismiss = { keypadTarget = null },
                onClear = {
                    val nextList = draft.exercises.mapIndexed { i, item ->
                        if (i != target.exerciseIndex) item
                        else item.copy(sets = item.sets.map { st ->
                            if (st.setNumber != target.setNumber) st
                            else when (target.field) {
                                KeypadField.KG -> st.copy(weightKg = null)
                                KeypadField.REPS, KeypadField.SECONDS -> st.copy(reps = null)
                                KeypadField.EFFORT -> st.copy(rir = null)
                            }
                        })
                    }
                    onDraftChange(draft.copy(exercises = nextList))
                    keypadTarget = null
                },
                onApply = { value ->
                    val nextList = draft.exercises.mapIndexed { i, item ->
                        if (i != target.exerciseIndex) item
                        else item.copy(sets = item.sets.map { st ->
                            if (st.setNumber != target.setNumber) st
                            else when (target.field) {
                                KeypadField.KG -> st.copy(weightKg = value)
                                KeypadField.REPS, KeypadField.SECONDS -> st.copy(reps = value.toInt())
                                KeypadField.EFFORT -> st.copy(rir = value)
                            }
                        })
                    }
                    onDraftChange(draft.copy(exercises = nextList))
                    keypadTarget = null
                }
            )
        }
    }

    // Add exercise live dialog
    if (showAddLiveDialog) {
        var liveSearch by remember { mutableStateOf("") }
        val filteredLiveCatalog = catalog.filter { cat ->
            val q = liveSearch.trim().lowercase()
            q.isEmpty() || cat.name.lowercase().contains(q)
        }
        AlertDialog(
            onDismissRequest = { showAddLiveDialog = false },
            containerColor = t.surface,
            title = { Text("Aggiungi esercizio al volo", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = liveSearch,
                        onValueChange = { liveSearch = it },
                        placeholder = { Text("Cerca esercizio...", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(t.inputRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = t.accent,
                            unfocusedBorderColor = t.border,
                            focusedTextColor = t.text,
                            unfocusedTextColor = t.text,
                            focusedContainerColor = t.surface2,
                            unfocusedContainerColor = t.surface2
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredLiveCatalog.forEach { cat ->
                            val alreadyIn = draft.exercises.any {
                                it.programExercise.catalogId == cat.id ||
                                    it.programExercise.name.equals(cat.name, ignoreCase = true)
                            }
                            Surface(
                                shape = RoundedCornerShape(t.inputRadius),
                                color = t.surface2,
                                border = if (alreadyIn) BorderStroke(1.dp, t.ok.copy(alpha = 0.55f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val now = Clock.System.now().toEpochMilliseconds()
                                        val pe = programExerciseFromCatalog(cat, now)
                                        val hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(pe, logs)
                                        val newDraftEx = ActiveExerciseDraft(
                                            programExercise = pe,
                                            sets = hints.mapIndexed { idx, h ->
                                                ActiveSetDraft(
                                                    setNumber = idx + 1,
                                                    rir = pe.rirTarget ?: h.rir ?: 2.0,
                                                    prevWeightKg = h.weightKg,
                                                    prevReps = h.reps,
                                                    prevRir = h.rir ?: pe.rirTarget
                                                )
                                            }
                                        )
                                        onDraftChange(draft.copy(exercises = draft.exercises + newDraftEx, structureModified = true))
                                        structureDismissed = false
                                        showAddLiveDialog = false
                                        onMessage("✓ ${cat.name} aggiunto!")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${cat.muscleGroup.label} · ${cat.equipment.label}" +
                                                if (alreadyIn) " · ✓ Nella seduta" else "",
                                            color = if (alreadyIn) t.ok else t.muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = if (alreadyIn) "+1" else "+ Aggiungi",
                                        color = t.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddLiveDialog = false }) { Text("Chiudi", color = t.muted) }
            }
        )
    }

    // Finish & Save Summary Dialog
    if (showSummaryDialog) {
        val prHighlights = draft.exercises.mapNotNull { exDraft ->
            val pe = exDraft.programExercise
            val lookupId = pe.catalogId ?: pe.id
            if (pe.isBodyweight || pe.isTimed || lookupId !in preferences.tracked1RmExerciseIds) return@mapNotNull null
            val loggedSets = exDraft.sets.filter { it.completed }.map {
                LoggedSet(it.setNumber, it.weightKg, it.reps, null, it.rir, true)
            }
            val best = OneRmCalculator.bestEstimateForSets(loggedSets, pe.isBodyweight, pe.isTimed) ?: return@mapNotNull null
            pe.name to best.roundedKg
        }

        val dismissAndMaybeResume = {
            showSummaryDialog = false
            if (resumeTimerOnSummaryCancel) {
                val now = Clock.System.now().toEpochMilliseconds()
                nowEpochMs = now
                onDraftChange(SessionStopwatch.startOrResume(draft, now))
                resumeTimerOnSummaryCancel = false
            }
        }

        AlertDialog(
            onDismissRequest = dismissAndMaybeResume,
            containerColor = t.surface,
            title = { Text("Riepilogo Fine Seduta", color = t.text, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(draft.title, color = t.muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(color = t.surface2, shape = RoundedCornerShape(t.inputRadius), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Durata", color = t.muted, fontSize = 11.sp)
                                Text(fmtClock(elapsedSec), color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Surface(color = t.surface2, shape = RoundedCornerShape(t.inputRadius), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Serie", color = t.muted, fontSize = 11.sp)
                                Text("$doneSets/$totalSets", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    if (prHighlights.isNotEmpty()) {
                        Surface(color = t.okBg, shape = RoundedCornerShape(t.inputRadius), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("1RM STIMATI REGISTRATI OGGI", color = t.ok, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                prHighlights.forEach { (exName, oneRm) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(exName, color = t.ok, fontSize = 12.sp)
                                        Text("${fmtIt(oneRm, 1)} kg", color = t.ok, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OmniFitSectionLabel("Nota generale della seduta")
                        OutlinedTextField(
                            value = draft.sessionNote,
                            onValueChange = { onDraftChange(draft.copy(sessionNote = it)) },
                            placeholder = { Text("Come ti sei sentito oggi? Energia, focus, fastidi...", fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(t.inputRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = t.accent,
                                unfocusedBorderColor = t.border,
                                focusedTextColor = t.text,
                                unfocusedTextColor = t.text,
                                focusedContainerColor = t.surface2,
                                unfocusedContainerColor = t.surface2,
                                cursorColor = t.accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = "Salvando aggiorni Diario cronologico, riferimenti della prossima seduta, Progressi 1RM e Calendario locale.",
                        color = t.muted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                OmniFitPillButton(
                    text = "Conferma e Salva",
                    onClick = {
                        if (doneSets == 0) {
                            onMessage("Completa almeno una serie prima di salvare.")
                            return@OmniFitPillButton
                        }
                        val completedAt = Clock.System.now().toEpochMilliseconds()
                        val finalDurationSec = SessionStopwatch.currentElapsedSec(draft, completedAt)
                        val log = WorkoutSessionLog(
                            id = "log_$completedAt",
                            source = draft.source,
                            mesocycleId = draft.ref.mesocycleId,
                            weekNumber = draft.ref.weekNumber,
                            workoutDayId = draft.ref.dayId ?: draft.ref.singleTemplateId ?: "session",
                            workoutName = draft.title,
                            startedAtEpochMs = draft.startedAtEpochMs,
                            completedAtEpochMs = completedAt,
                            durationSec = finalDurationSec,
                            sessionNote = draft.sessionNote.trim(),
                            lcaStatus = if (isPt) draft.lcaStatus else null,
                            exercises = draft.exercises.mapNotNull { exDraft ->
                                val completed = exDraft.sets.filter { it.completed }
                                if (completed.isEmpty() && exDraft.todayNote.isBlank()) return@mapNotNull null
                                val pe = exDraft.programExercise
                                LoggedExercise(
                                    exerciseId = pe.id,
                                    catalogId = pe.catalogId,
                                    name = pe.name,
                                    isBodyweight = pe.isBodyweight,
                                    isTimed = pe.isTimed,
                                    todayNote = exDraft.todayNote.trim(),
                                    sets = completed.map { st ->
                                        LoggedSet(
                                            setNumber = st.setNumber,
                                            weightKg = if (pe.isBodyweight) null else st.weightKg,
                                            reps = if (pe.isTimed) null else st.reps,
                                            durationSec = if (pe.isTimed) st.reps else null,
                                            rir = st.rir,
                                            completed = true
                                        )
                                    }
                                )
                            }
                        )
                        showSummaryDialog = false
                        resumeTimerOnSummaryCancel = false
                        holdExId = null
                        onFinishAndSave(log)
                    },
                    primary = true
                )
            },
            dismissButton = {
                TextButton(onClick = dismissAndMaybeResume) {
                    Text("Continua", color = t.muted)
                }
            }
        )
    }
}

@Composable
private fun ValueCell(
    actualText: String?,
    placeholderText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    val hasActual = actualText != null
    val display = actualText ?: placeholderText ?: "—"
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(t.inputRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.inputRadius),
        color = t.surface2,
        border = BorderStroke(1.dp, if (hasActual) t.accent.copy(alpha = 0.45f) else t.border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = display,
                color = if (hasActual) t.text else t.muted.copy(alpha = 0.55f),
                fontSize = 14.sp,
                fontWeight = if (hasActual) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiarySummaryLine(
    prefix: String,
    row: com.omnifit.shared.domain.ExerciseDiaryRow,
    isBw: Boolean,
    color: Color
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(prefix, color = color, fontSize = 12.sp)
        val txt = if (isBw || row.maxWeightKg == null) row.repsSummary else "${fmtIt(row.maxWeightKg!!, 2)} kg × ${row.repsSummary}"
        Text(txt, color = color, fontSize = 12.sp)
    }
}

@Composable
private fun SedutaPrescriptionPill(
    text: String,
    primaryAccent: Boolean = false,
    subtleAccentBorder: Boolean = false
) {
    val t = LocalOmniFitTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (primaryAccent) t.accentSoft else t.surface2,
        border = BorderStroke(
            width = if (primaryAccent || subtleAccentBorder) 1.5.dp else 1.dp,
            color = when {
                primaryAccent -> t.accent.copy(alpha = 0.7f)
                subtleAccentBorder -> t.accent.copy(alpha = 0.55f)
                else -> t.border
            }
        )
    ) {
        Text(
            text = text,
            color = if (primaryAccent) t.accentSoftFg else t.text,
            fontSize = 13.sp,
            fontWeight = if (primaryAccent) FontWeight.ExtraBold else FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}
