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
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.MesocycleGenerator
import com.omnifit.shared.domain.SchedaTextFormatter
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedaOverviewScreen(
    scheda: Mesocycle,
    effortScale: EffortScale,
    onBack: () -> Unit,
    onEditScheda: (() -> Unit)?,
    onStartDay: (weekNumber: Int, day: WorkoutDayTemplate) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val clipboard = LocalClipboardManager.current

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

    fun copyCurrentView() {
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
            IconButton(onClick = ::copyCurrentView) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copia testo scheda",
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

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        onClick = ::copyCurrentView,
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
