package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.platform.rememberHtmlPrinter
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.app.ui.components.fmtIt
import com.omnifit.app.ui.components.fmtShortDateIt
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.MesocycleGenerator
import com.omnifit.shared.domain.SchedaHistoryFormatter
import com.omnifit.shared.domain.SchedaTextFormatter
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedaOverviewScreen(
    scheda: Mesocycle,
    logs: List<WorkoutSessionLog>,
    effortScale: EffortScale,
    onBack: () -> Unit,
    onEditScheda: (() -> Unit)?,
    onStartDay: (weekNumber: Int, day: WorkoutDayTemplate) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val clipboard = LocalClipboardManager.current
    val htmlPrinter = rememberHtmlPrinter()

    val schedaLogs = remember(scheda.id, logs) {
        SchedaHistoryFormatter.filterLogsForScheda(scheda, logs)
    }
    val historySummary = remember(schedaLogs) {
        SchedaHistoryFormatter.summarize(schedaLogs)
    }
    val exerciseGroups = remember(scheda, schedaLogs) {
        SchedaHistoryFormatter.groupByExercise(scheda, schedaLogs)
    }

    var activeSectionTab by remember(scheda.id) { mutableIntStateOf(0) } // 0 = Scheda, 1 = Storico
    var historyViewMode by remember(scheda.id) { mutableIntStateOf(0) } // 0 = Per seduta, 1 = Per esercizio

    val initialWeek = scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }?.weekNumber
        ?: scheda.weeks.firstOrNull()?.weekNumber
        ?: 1
    var selectedWeekNum by remember(scheda.id) { mutableIntStateOf(initialWeek) }

    val displayedWeek = scheda.weeks.firstOrNull { it.weekNumber == selectedWeekNum }
        ?: scheda.weeks.firstOrNull()
    val displayedDays = displayedWeek?.days?.takeIf { it.isNotEmpty() } ?: scheda.templateDays
    val customizedKeys = remember(scheda) { MesocycleGenerator.detectCustomizedWeekDayKeys(scheda) }

    val dayWord = if (displayedDays.size == 1) "giorno" else "giorni"
    val giornataWord = if (displayedDays.size == 1) "giornata" else "giornate"
    val totalExercises = displayedDays.sumOf { it.exercises.size }
    val totalSets = displayedDays.sumOf { d -> d.exercises.sumOf { it.setsCount } }

    val isDisplayedWeekCustomized = displayedWeek != null && displayedWeek.days.indices.any { idx ->
        MesocycleGenerator.weekDayKey(displayedWeek.weekNumber, idx) in customizedKeys
    }

    fun copySchedaView() {
        val text = SchedaTextFormatter.formatSchedaText(
            scheda = scheda,
            weekNumber = displayedWeek?.weekNumber,
            effortScale = effortScale
        )
        clipboard.setText(AnnotatedString(text))
        onMessage(
            if (scheda.hasWeeks && displayedWeek != null) {
                "Settimana ${displayedWeek.weekNumber} copiata negli appunti!"
            } else {
                "Scheda copiata negli appunti!"
            }
        )
    }

    fun copyHistoryReport() {
        val text = SchedaHistoryFormatter.formatPlainText(
            scheda = scheda,
            logs = schedaLogs,
            effortScale = effortScale,
            formatDate = ::fmtShortDateIt
        )
        clipboard.setText(AnnotatedString(text))
        onMessage("Archivio scheda copiato negli appunti!")
    }

    fun printHistoryPdf() {
        val html = SchedaHistoryFormatter.formatPrintableHtml(
            scheda = scheda,
            logs = schedaLogs,
            effortScale = effortScale,
            formatDate = ::fmtShortDateIt
        )
        val started = htmlPrinter("OmniFit_Archivio_${scheda.name}", html)
        if (!started) {
            onMessage("Stampa PDF non disponibile su questo dispositivo.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.background)
            .safeDrawingPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Indietro",
                    tint = t.text
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = scheda.name,
                    color = t.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (scheda.hasWeeks) {
                        "${scheda.weeks.size} settimane · ${displayedDays.size} $dayWord/sett" +
                            if (scheda.deloadLastWeek) " · Scarico finale" else ""
                    } else {
                        "Scheda libera · ${displayedDays.size} $dayWord"
                    },
                    color = t.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    if (activeSectionTab == 0) copySchedaView() else copyHistoryReport()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = if (activeSectionTab == 0) "Copia testo scheda" else "Copia archivio scheda",
                    tint = t.text,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (onEditScheda != null) {
                OmniFitPillButton(
                    text = "Modifica",
                    onClick = onEditScheda,
                    primary = false,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }

        HorizontalDivider(color = t.border, thickness = 1.dp)

        // Section Switcher: Scheda vs Archivio/Storico
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OmniFitSegmentedRow(
                options = listOf(
                    "Scheda",
                    if (schedaLogs.isEmpty()) "Archivio" else "Archivio (${schedaLogs.size})"
                ),
                selectedIndex = activeSectionTab,
                onSelect = { activeSectionTab = it }
            )
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeSectionTab == 1) {
                SchedaHistoryTabContent(
                    schedaLogs = schedaLogs,
                    summary = historySummary,
                    exerciseGroups = exerciseGroups,
                    effortScale = effortScale,
                    viewMode = historyViewMode,
                    onSelectViewMode = { historyViewMode = it },
                    onCopyReport = ::copyHistoryReport,
                    onPrintPdf = ::printHistoryPdf
                )
                Spacer(Modifier.height(16.dp))
            } else {
            // Week Selector (only when scheda has weeks)
            if (scheda.hasWeeks && scheda.weeks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scheda.weeks.forEach { wk ->
                        val hasCustom = wk.days.indices.any { idx ->
                            MesocycleGenerator.weekDayKey(wk.weekNumber, idx) in customizedKeys
                        }
                        val label = buildString {
                            append("S${wk.weekNumber}")
                            if (hasCustom) append(" ★")
                            if (wk.isDeload) append(" · Scarico")
                        }
                        OmniFitPillButton(
                            text = label,
                            onClick = { selectedWeekNum = wk.weekNumber },
                            primary = wk.weekNumber == displayedWeek?.weekNumber
                        )
                    }
                }
            }

            // Summary & 1-Tap Copy Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(t.inputRadius),
                color = t.surface2,
                border = BorderStroke(1.dp, t.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${displayedDays.size} $giornataWord · $totalExercises esercizi · $totalSets serie",
                            color = t.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        val hintText = when {
                            displayedWeek?.isDeload == true -> "Settimana di scarico (-1 serie)"
                            isDisplayedWeekCustomized -> "★ Settimana personalizzata"
                            else -> null
                        }
                        if (hintText != null) {
                            Text(
                                text = hintText,
                                color = t.muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    OmniFitPillButton(
                        text = "Copia testo",
                        onClick = ::copySchedaView,
                        primary = false,
                        soft = true
                    )
                }
            }

            // Stacked Day Cards
            if (displayedDays.isEmpty()) {
                OmniFitCard(tonal = true) {
                    Text(
                        text = "Nessuna giornata configurata in questa scheda.",
                        color = t.muted,
                        fontSize = 13.sp
                    )
                }
            } else {
                displayedDays.forEachIndexed { dayIdx, day ->
                    val dayTotalSets = day.exercises.sumOf { it.setsCount }
                    OmniFitCard {
                        // Day Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(t.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${dayIdx + 1}",
                                        color = t.accentSoftFg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = day.name,
                                        color = t.text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${day.exercises.size} es. · $dayTotalSets serie",
                                        color = t.muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            OmniFitPillButton(
                                text = "▶ Inizia",
                                onClick = { onStartDay(displayedWeek?.weekNumber ?: 1, day) },
                                primary = true,
                                enabled = day.exercises.isNotEmpty()
                            )
                        }

                        // Optional Warmup Note
                        if (day.warmupNote.isNotBlank()) {
                            Surface(
                                color = t.surface2,
                                shape = RoundedCornerShape(t.inputRadius),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Riscaldamento: ${day.warmupNote.trim()}",
                                    color = t.muted,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Optional Coach Week Notes
                        val coachNote = day.coachWeekNotes?.trim()
                        if (!coachNote.isNullOrBlank()) {
                            Surface(
                                color = t.accentSoft,
                                shape = RoundedCornerShape(t.inputRadius),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Coach: $coachNote",
                                    color = t.accentSoftFg,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Exercises
                        if (day.exercises.isEmpty()) {
                            Text(
                                text = "Nessun esercizio in questa giornata.",
                                color = t.muted,
                                fontSize = 12.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                day.exercises.forEachIndexed { exIdx, ex ->
                                    val prevLinked = exIdx > 0 && day.exercises[exIdx - 1].supersetWithNext
                                    val nextLinked = ex.supersetWithNext && exIdx < day.exercises.lastIndex
                                    SchedaOverviewExerciseItem(
                                        index = exIdx + 1,
                                        exercise = ex,
                                        effortScale = effortScale,
                                        prevLinked = prevLinked,
                                        nextLinked = nextLinked
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchedaOverviewExerciseItem(
    index: Int,
    exercise: ProgramExercise,
    effortScale: EffortScale,
    prevLinked: Boolean,
    nextLinked: Boolean
) {
    val t = LocalOmniFitTokens.current
    val inSuperset = prevLinked || nextLinked

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.inputRadius),
        color = t.surface2,
        border = BorderStroke(
            width = 1.dp,
            color = if (inSuperset) t.accent.copy(alpha = 0.5f) else t.border
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (inSuperset) {
                Surface(
                    color = t.accentSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (prevLinked) "+ SUPERSET" else "SUPERSET",
                        color = t.accentSoftFg,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Title + micro-badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$index. ${exercise.name}",
                    color = t.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (exercise.isBodyweight) {
                    OverviewMicroTag(label = "BW")
                }
                if (exercise.isUnilateral) {
                    OverviewMicroTag(label = "Dx/Sx")
                }
            }

            // Prescription pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val spec = exercise.repsSpec.ifBlank {
                    if (exercise.isTimed) "${exercise.targetSec ?: 45}s" else "10"
                }
                val setsReps = if (spec.contains('/')) {
                    "${exercise.setsCount} serie ($spec)"
                } else {
                    "${exercise.setsCount} × $spec"
                }
                OverviewPrescriptionPill(text = setsReps, accent = true)

                exercise.rirTarget?.let { rir ->
                    val displayVal = EffortScaleConverter.toDisplayValue(rir, effortScale)
                    val formatted = EffortScaleConverter.formatEffortNumber(displayVal)
                    OverviewPrescriptionPill(text = "${effortScale.name} $formatted")
                }

                if (exercise.restSec > 0) {
                    OverviewPrescriptionPill(text = "Rec ${formatOverviewRest(exercise.restSec)}")
                }

                exercise.tempo?.takeIf { it.isNotBlank() }?.let { tempo ->
                    OverviewPrescriptionPill(text = "Tempo ${tempo.trim()}")
                }

                exercise.ptTargetLabel?.takeIf { it.isNotBlank() }?.let { target ->
                    OverviewPrescriptionPill(text = "Target ${target.trim()}", accent = true)
                }
            }

            // Fixed note
            if (exercise.fixedNote.isNotBlank()) {
                Text(
                    text = exercise.fixedNote.trim(),
                    color = t.muted,
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun OverviewMicroTag(label: String) {
    val t = LocalOmniFitTokens.current
    Surface(
        color = t.surface3,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            color = t.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun OverviewPrescriptionPill(
    text: String,
    accent: Boolean = false
) {
    val t = LocalOmniFitTokens.current
    Surface(
        color = if (accent) t.accentSoft else t.surface,
        shape = RoundedCornerShape(999.dp),
        border = if (accent) null else BorderStroke(1.dp, t.border)
    ) {
        Text(
            text = text,
            color = if (accent) t.accentSoftFg else t.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun formatOverviewRest(restSec: Int): String {
    if (restSec < 60) return "${restSec}s"
    val mins = restSec / 60
    val rem = restSec % 60
    return if (rem == 0) "${mins}'" else "${mins}'${rem.toString().padStart(2, '0')}\""
}

@Composable
private fun SchedaHistoryTabContent(
    schedaLogs: List<WorkoutSessionLog>,
    summary: com.omnifit.shared.domain.SchedaHistorySummary,
    exerciseGroups: List<com.omnifit.shared.domain.ExerciseProgressGroup>,
    effortScale: EffortScale,
    viewMode: Int,
    onSelectViewMode: (Int) -> Unit,
    onCopyReport: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val t = LocalOmniFitTokens.current

    if (schedaLogs.isEmpty()) {
        OmniFitCard(tonal = true) {
            Text(
                text = "Nessuna seduta ancora registrata per questa scheda.",
                color = t.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Appena completi una seduta di questa scheda, qui troverai lo storico completo, la progressione per esercizio e la stampa PDF.",
                color = t.muted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
        return
    }

    val periodLabel = if (summary.firstSessionEpochMs != null && summary.lastSessionEpochMs != null) {
        val first = fmtShortDateIt(summary.firstSessionEpochMs!!)
        val last = fmtShortDateIt(summary.lastSessionEpochMs!!)
        if (first == last) first else "$first → $last"
    } else {
        "—"
    }

    // Summary & Export Card
    OmniFitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RESOCONTO SCHEDA",
                color = t.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp
            )
            Text(
                text = periodLabel,
                color = t.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryKpiTile("Sedute", "${summary.sessionsCount}", Modifier.weight(1f))
            HistoryKpiTile("Serie", "${summary.totalSetsCompleted}", Modifier.weight(1f))
            HistoryKpiTile(
                label = if (summary.totalVolumeKg > 0.0) "Volume" else "Tempo",
                value = if (summary.totalVolumeKg > 0.0) "${fmtIt(summary.totalVolumeKg, 0)} kg" else formatHistoryDuration(summary.totalDurationSec),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OmniFitPillButton(
                text = "Copia testo",
                onClick = onCopyReport,
                primary = false,
                soft = true,
                modifier = Modifier.weight(1f)
            )
            OmniFitPillButton(
                text = "Stampa / PDF",
                onClick = onPrintPdf,
                primary = true,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Sub-view Switcher: Per seduta vs Per esercizio
    OmniFitSegmentedRow(
        options = listOf("Per seduta", "Per esercizio"),
        selectedIndex = viewMode,
        onSelect = onSelectViewMode
    )

    if (viewMode == 0) {
        // Chronological Sessions (newest first)
        schedaLogs.forEach { log ->
            OmniFitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val weekPrefix = log.weekNumber?.let { "S$it · " } ?: ""
                        Text(
                            text = "$weekPrefix${log.workoutName}",
                            color = t.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val durSuffix = if (log.durationSec > 0) " · ${formatHistoryDuration(log.durationSec)}" else ""
                        Text(
                            text = "${fmtShortDateIt(log.completedAtEpochMs)}$durSuffix",
                            color = t.muted,
                            fontSize = 11.sp
                        )
                    }
                    val doneSets = log.exercises.sumOf { ex ->
                        val c = ex.sets.count { it.completed }
                        if (c > 0) c else ex.sets.size
                    }
                    Surface(
                        color = t.accentSoft,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$doneSets serie",
                            color = t.accentSoftFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                if (log.sessionNote.isNotBlank()) {
                    Text(
                        text = "Nota seduta: ${log.sessionNote.trim()}",
                        color = t.muted,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 17.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    log.exercises.forEach { ex ->
                        val effectiveSets = ex.sets.filter { it.completed }.ifEmpty { ex.sets }
                        if (effectiveSets.isEmpty()) return@forEach
                        Surface(
                            color = t.surface2,
                            shape = RoundedCornerShape(t.inputRadius),
                            border = BorderStroke(1.dp, t.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = ex.name,
                                    color = t.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                effectiveSets.forEachIndexed { idx, set ->
                                    Text(
                                        text = "${idx + 1}. ${SchedaHistoryFormatter.formatSetLine(ex, set, effortScale)}",
                                        color = t.muted,
                                        fontSize = 12.sp
                                    )
                                }
                                if (ex.todayNote.isNotBlank()) {
                                    Text(
                                        text = "Nota: ${ex.todayNote.trim()}",
                                        color = t.muted,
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
    } else {
        // Progression by Exercise
        exerciseGroups.forEach { group ->
            OmniFitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.name,
                        color = t.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    group.deltaWeightKg?.let { delta ->
                        val sign = if (delta >= 0) "+" else ""
                        val deltaColor = if (delta >= 0) t.ok else t.err
                        Surface(
                            color = deltaColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$sign${fmtIt(delta, 2)} kg",
                                color = deltaColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    group.entries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val wkTag = entry.weekNumber?.let { " · S$it" } ?: ""
                            Text(
                                text = "${fmtShortDateIt(entry.completedAtEpochMs)}$wkTag",
                                color = t.muted,
                                fontSize = 12.sp
                            )
                            Text(
                                text = entry.setsSummary,
                                color = t.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (entry.todayNote.isNotBlank()) {
                            Text(
                                text = "  ↳ ${entry.todayNote}",
                                color = t.muted,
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

@Composable
private fun HistoryKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = modifier,
        color = t.surface2,
        shape = RoundedCornerShape(t.inputRadius),
        border = BorderStroke(1.dp, t.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                color = t.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                color = t.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatHistoryDuration(totalSec: Int): String {
    val mins = (totalSec.coerceAtLeast(0) + 30) / 60
    if (mins < 60) return "${mins}m"
    val h = mins / 60
    val m = mins % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}
