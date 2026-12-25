package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnifit.app.platform.PlatformBackHandler
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.app.ui.components.ExerciseEditorMode
import com.omnifit.app.ui.components.WorkoutEditorHandle
import com.omnifit.app.ui.components.WorkoutExerciseEditor
import com.omnifit.app.ui.components.slugifyId
import com.omnifit.shared.domain.MesocycleGenerator
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import kotlinx.datetime.Clock

private data class WeekDayEditTarget(
    val weekNumber: Int,
    val dayIndex: Int,
    val day: WorkoutDayTemplate
)

@Composable
fun SchedaWizardScreen(
    existing: Mesocycle?,
    importableTemplates: List<WorkoutDayTemplate>,
    catalog: List<CatalogExercise>,
    effortScale: EffortScale,
    onBack: () -> Unit,
    onSave: (Mesocycle) -> Unit,
    onCreateCustomCatalog: (CatalogExercise) -> Unit,
    onDeleteCustomCatalog: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var step by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf(existing?.name.orEmpty()) }
    var hasWeeks by remember { mutableStateOf(existing?.hasWeeks ?: true) }
    var durationWeeks by remember {
        mutableIntStateOf(
            if (existing != null && existing.hasWeeks) existing.weeks.size.coerceIn(2, 16) else 6
        )
    }
    var durationText by remember { mutableStateOf(durationWeeks.toString()) }
    // Scarico automatico deselezionato di default per tutte le nuove schede
    var deloadLastWeek by remember {
        mutableStateOf(
            if (existing != null && existing.hasWeeks) existing.deloadLastWeek else false
        )
    }
    var templateDays by remember {
        mutableStateOf(
            existing?.templateDays?.takeIf { it.isNotEmpty() }
                ?: existing?.weeks?.firstOrNull()?.days?.takeIf { it.isNotEmpty() }
                ?: MesocycleGenerator.defaultDaysForCount(3)
        )
    }
    var selectedDayIdx by remember { mutableIntStateOf(0) }
    var activeEditorHandle by remember { mutableStateOf<WorkoutEditorHandle?>(null) }

    var customizedKeys by remember {
        mutableStateOf(
            if (existing != null && existing.hasWeeks) {
                MesocycleGenerator.detectCustomizedWeekDayKeys(existing)
            } else {
                emptySet()
            }
        )
    }
    var weeksState by remember {
        mutableStateOf<List<MesocycleWeek>>(
            if (existing != null && existing.hasWeeks) existing.weeks else emptyList()
        )
    }
    var selectedWeekNumber by remember {
        mutableIntStateOf(existing?.selectedWeek?.coerceIn(1, durationWeeks) ?: 1)
    }
    var editingWeekTarget by remember { mutableStateOf<WeekDayEditTarget?>(null) }

    fun normalizedDays(sourceDays: List<WorkoutDayTemplate> = templateDays): List<WorkoutDayTemplate> =
        sourceDays.mapIndexed { idx, d ->
            val code = ('A' + idx).toString()
            d.copy(
                dayCode = code,
                name = d.name.trim().ifBlank { "Giorno ${idx + 1}" },
                warmupNote = d.warmupNote.trim()
            )
        }

    fun commitActiveDay(): List<WorkoutDayTemplate> {
        val handle = activeEditorHandle ?: return templateDays
        val currentIdx = selectedDayIdx.coerceIn(0, templateDays.lastIndex)
        val committed = handle.commitPendingKeep()
        val updated = templateDays.mapIndexed { idx, day ->
            if (idx == currentIdx) day.copy(exercises = committed) else day
        }
        templateDays = updated
        return updated
    }

    fun syncWeeksForStep3(daysSnapshot: List<WorkoutDayTemplate> = templateDays) {
        val cleanDays = normalizedDays(daysSnapshot)
        weeksState = MesocycleGenerator.reconcileWeeks(
            existingWeeks = weeksState,
            customizedKeys = customizedKeys,
            durationWeeks = durationWeeks,
            templateDays = cleanDays,
            deloadLastWeek = deloadLastWeek,
            source = existing?.source ?: WorkoutSource.PERSONAL
        )
        selectedWeekNumber = selectedWeekNumber.coerceIn(1, durationWeeks)
    }

    fun saveFreeScheda(daysSnapshot: List<WorkoutDayTemplate>) {
        if (daysSnapshot.all { it.exercises.isEmpty() }) {
            onMessage("Inserisci almeno un esercizio in una seduta.")
            return
        }
        val now = Clock.System.now().toEpochMilliseconds()
        val cleanDays = normalizedDays(daysSnapshot)
        val finalName = title.trim().ifBlank {
            if (cleanDays.size == 1) cleanDays.first().name else "Scheda ${cleanDays.size} giorni"
        }
        val dayWord = if (cleanDays.size == 1) "giorno" else "giorni"
        onSave(
            Mesocycle(
                id = existing?.id ?: slugifyId("scheda", finalName, now),
                name = finalName,
                source = existing?.source ?: WorkoutSource.PERSONAL,
                weeks = MesocycleGenerator.generateFreeWeek(cleanDays, existing?.source ?: WorkoutSource.PERSONAL),
                isActive = true,
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                splitName = "Libera · ${cleanDays.size} $dayWord",
                deloadLastWeek = false,
                templateDays = cleanDays,
                selectedWeek = 1,
                hasWeeks = false
            )
        )
    }

    fun saveMultiWeekScheda() {
        val cleanDays = normalizedDays(templateDays)
        val finalWeeks = weeksState.ifEmpty {
            MesocycleGenerator.generateWeeks(
                durationWeeks = durationWeeks,
                templateDays = cleanDays,
                deloadLastWeek = deloadLastWeek,
                source = existing?.source ?: WorkoutSource.PERSONAL
            )
        }
        if (finalWeeks.all { wk -> wk.days.all { it.exercises.isEmpty() } }) {
            onMessage("Inserisci almeno un esercizio in una seduta.")
            return
        }
        val now = Clock.System.now().toEpochMilliseconds()
        val dayWord = if (cleanDays.size == 1) "giorno" else "giorni"
        val finalName = title.trim().ifBlank { "Scheda $durationWeeks sett." }
        onSave(
            Mesocycle(
                id = existing?.id ?: slugifyId("scheda", finalName, now),
                name = finalName,
                source = existing?.source ?: WorkoutSource.PERSONAL,
                weeks = finalWeeks,
                isActive = true,
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                splitName = "${cleanDays.size} $dayWord/sett",
                deloadLastWeek = deloadLastWeek,
                templateDays = cleanDays,
                selectedWeek = (existing?.selectedWeek ?: 1).coerceIn(1, finalWeeks.size),
                hasWeeks = true
            )
        )
    }

    PlatformBackHandler(enabled = step > 1 && editingWeekTarget == null) {
        if (step == 2) commitActiveDay()
        step -= 1
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = t.accent,
        unfocusedBorderColor = t.border,
        focusedTextColor = t.text,
        unfocusedTextColor = t.text,
        focusedLabelColor = t.accent,
        unfocusedLabelColor = t.muted,
        cursorColor = t.accent,
        focusedContainerColor = t.surface2,
        unfocusedContainerColor = t.surface2
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.background)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro", tint = t.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (existing == null) "Nuova Scheda" else "Modifica Scheda",
                    color = t.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (hasWeeks) {
                        "$durationWeeks settimane · ${templateDays.size} ${if (templateDays.size == 1) "giorno" else "giorni"}"
                    } else {
                        "Durata libera · ${templateDays.size} ${if (templateDays.size == 1) "giorno" else "giorni"}"
                    },
                    color = t.muted,
                    fontSize = 11.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val stepLabels = if (hasWeeks) {
                listOf("1. Struttura", "2. Sedute Base", "3. Settimane")
            } else {
                listOf("1. Struttura", "2. Sedute")
            }
            val safeStep = step.coerceIn(1, stepLabels.size)
            if (safeStep != step) step = safeStep

            OmniFitSegmentedRow(
                options = stepLabels,
                selectedIndex = safeStep - 1,
                onSelect = { idx ->
                    val target = idx + 1
                    val updatedDays = if (step == 2) commitActiveDay() else templateDays
                    if (target == 3) {
                        if (updatedDays.all { it.exercises.isEmpty() }) {
                            onMessage("Inserisci almeno un esercizio in una seduta.")
                            return@OmniFitSegmentedRow
                        }
                        syncWeeksForStep3(updatedDays)
                    }
                    step = target
                }
            )

            when (safeStep) {
                1 -> {
                    OmniFitCard {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Nome scheda") },
                            placeholder = { Text("Es. Ipertrofia Casa / Full Body") },
                            singleLine = true,
                            shape = RoundedCornerShape(t.inputRadius),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OmniFitSectionLabel("Durata")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OmniFitPillButton(
                                text = "Libera",
                                onClick = { hasWeeks = false },
                                primary = !hasWeeks,
                                modifier = Modifier.weight(1.25f)
                            )
                            listOf(4, 6, 8).forEach { w ->
                                OmniFitPillButton(
                                    text = "$w sett",
                                    onClick = {
                                        hasWeeks = true
                                        durationWeeks = w
                                        durationText = w.toString()
                                    },
                                    primary = hasWeeks && durationWeeks == w,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (hasWeeks) "Oppure durata personalizzata (2–16 sett.):" else "Scheda senza scadenza a settimane",
                                color = t.muted,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            OutlinedTextField(
                                value = if (hasWeeks) durationText else "",
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(2)
                                    durationText = digits
                                    digits.toIntOrNull()?.let { parsed ->
                                        if (parsed in 2..16) {
                                            hasWeeks = true
                                            durationWeeks = parsed
                                        }
                                    }
                                },
                                placeholder = { Text("sett", color = t.muted, fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(t.inputRadius),
                                colors = fieldColors,
                                modifier = Modifier.width(72.dp)
                            )
                        }

                        OmniFitSectionLabel("Giorni di allenamento")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..7).forEach { count ->
                                val selected = templateDays.size == count
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(t.buttonRadius))
                                        .clickable {
                                            templateDays = MesocycleGenerator.resizeTemplateDays(
                                                current = templateDays,
                                                targetCount = count,
                                                source = existing?.source ?: WorkoutSource.PERSONAL
                                            )
                                            selectedDayIdx = selectedDayIdx.coerceIn(0, templateDays.lastIndex)
                                        },
                                    shape = RoundedCornerShape(t.buttonRadius),
                                    color = if (selected) t.accent else t.surface2,
                                    border = if (selected) null else BorderStroke(1.dp, t.border)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            color = if (selected) t.accentFg else t.text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(t.inputRadius),
                            color = t.surface2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Nomi delle sedute",
                                    color = t.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                templateDays.forEachIndexed { idx, day ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = "${idx + 1}",
                                                color = t.accentSoftFg,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = day.name,
                                            onValueChange = { raw ->
                                                templateDays = templateDays.mapIndexed { i, d ->
                                                    if (i == idx) d.copy(name = raw) else d
                                                }
                                            },
                                            placeholder = {
                                                Text(
                                                    text = "Giorno ${idx + 1} (es. Spinta)",
                                                    color = t.muted,
                                                    fontSize = 12.sp
                                                )
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(t.inputRadius),
                                            colors = fieldColors,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        if (hasWeeks) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(t.inputRadius))
                                    .clickable { deloadLastWeek = !deloadLastWeek },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = deloadLastWeek,
                                    onCheckedChange = { deloadLastWeek = it },
                                    colors = CheckboxDefaults.colors(checkedColor = t.accent, checkmarkColor = t.accentFg)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Scarico automatico ultima settimana",
                                        color = t.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Riduce automaticamente di 1 serie ogni esercizio nella Sett. $durationWeeks",
                                        color = t.muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    OmniFitPillButton(
                        text = "Avanti: Costruisci Sedute →",
                        onClick = { step = 2 },
                        primary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                2 -> {
                    val safeIdx = selectedDayIdx.coerceIn(0, templateDays.lastIndex)
                    val curDay = templateDays[safeIdx]
                    val curDisplayName = curDay.name.trim().ifBlank { "Giorno ${safeIdx + 1}" }

                    if (templateDays.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templateDays.forEachIndexed { idx, td ->
                                val pillLabel = td.name.trim().ifBlank { "Giorno ${idx + 1}" }
                                OmniFitPillButton(
                                    text = "$pillLabel (${td.exercises.size})",
                                    onClick = {
                                        commitActiveDay()
                                        selectedDayIdx = idx
                                    },
                                    primary = idx == safeIdx
                                )
                            }
                        }
                    }

                    OmniFitCard {
                        Text(curDisplayName, color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = curDay.warmupNote,
                            onValueChange = { note ->
                                templateDays = templateDays.mapIndexed { i, d ->
                                    if (i == safeIdx) d.copy(warmupNote = note) else d
                                }
                            },
                            label = { Text("Riscaldamento / nota seduta (opzionale)") },
                            placeholder = { Text("Es. 5 min mobilità spalle e anche") },
                            singleLine = true,
                            shape = RoundedCornerShape(t.inputRadius),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.runtime.key(curDay.id) {
                            WorkoutExerciseEditor(
                                exercises = curDay.exercises,
                                catalog = catalog,
                                effortScale = effortScale,
                                initialMode = if (curDay.exercises.isEmpty()) ExerciseEditorMode.KEEP else ExerciseEditorMode.CARD,
                                singleTemplatesToImport = importableTemplates,
                                copyFromDayA = if (safeIdx > 0) templateDays.firstOrNull() else null,
                                onExercisesChange = { next ->
                                    templateDays = templateDays.mapIndexed { i, d ->
                                        if (i == safeIdx) d.copy(exercises = next) else d
                                    }
                                },
                                onCreateCustomCatalog = onCreateCustomCatalog,
                                onDeleteCustomCatalog = onDeleteCustomCatalog,
                                onMessage = onMessage,
                                onRegisterCommitHandle = { activeEditorHandle = it }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OmniFitPillButton(
                            text = "← Struttura",
                            onClick = {
                                commitActiveDay()
                                step = 1
                            },
                            primary = false
                        )
                        if (hasWeeks) {
                            OmniFitPillButton(
                                text = "Avanti: Settimane →",
                                onClick = {
                                    val updated = commitActiveDay()
                                    if (updated.all { it.exercises.isEmpty() }) {
                                        onMessage("Inserisci almeno un esercizio in una seduta.")
                                        return@OmniFitPillButton
                                    }
                                    syncWeeksForStep3(updated)
                                    step = 3
                                },
                                primary = true,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            OmniFitPillButton(
                                text = if (existing == null) "Crea Scheda" else "Salva Scheda",
                                onClick = {
                                    val updated = commitActiveDay()
                                    saveFreeScheda(updated)
                                },
                                primary = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                else -> {
                    val activeWeeks = weeksState.ifEmpty {
                        MesocycleGenerator.generateWeeks(
                            durationWeeks = durationWeeks,
                            templateDays = normalizedDays(),
                            deloadLastWeek = deloadLastWeek,
                            source = existing?.source ?: WorkoutSource.PERSONAL
                        )
                    }
                    val currentWeek = activeWeeks.firstOrNull { it.weekNumber == selectedWeekNumber }
                        ?: activeWeeks.firstOrNull()

                    Surface(
                        shape = RoundedCornerShape(t.cardRadius),
                        color = t.accentSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = title.trim().ifBlank { "Scheda $durationWeeks sett." },
                                color = t.accentSoftFg,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "$durationWeeks settimane · ${templateDays.size} ${if (templateDays.size == 1) "giorno" else "giorni"}/sett" +
                                    if (deloadLastWeek) " · Scarico finale" else "",
                                color = t.accentSoftFg.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Seleziona una settimana e premi \"Personalizza\" per variare esercizi, serie o ripetizioni solo in quella settimana o da lì in poi.",
                                color = t.accentSoftFg.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    // Horizontal Week Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeWeeks.forEach { wk ->
                            val hasCustom = wk.days.indices.any { dayIdx ->
                                MesocycleGenerator.weekDayKey(wk.weekNumber, dayIdx) in customizedKeys
                            }
                            val label = buildString {
                                append("S${wk.weekNumber}")
                                if (wk.isDeload) append(" · Scarico")
                                if (hasCustom) append(" ★")
                            }
                            OmniFitPillButton(
                                text = label,
                                onClick = { selectedWeekNumber = wk.weekNumber },
                                primary = wk.weekNumber == currentWeek?.weekNumber
                            )
                        }
                    }

                    // Selected Week Detail & Per-Day Customization
                    currentWeek?.let { wk ->
                        val weekHasCustom = wk.days.indices.any { dayIdx ->
                            MesocycleGenerator.weekDayKey(wk.weekNumber, dayIdx) in customizedKeys
                        }
                        OmniFitCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Settimana ${wk.weekNumber}",
                                        color = t.text,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (wk.isDeload) "Settimana di scarico (-1 serie)" else "Settimana di progressione",
                                        color = if (wk.isDeload) t.warn else t.muted,
                                        fontSize = 11.sp
                                    )
                                }

                                Surface(
                                    color = if (wk.isDeload) t.warnBg else t.surface2,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (wk.isDeload) t.warn.copy(alpha = 0.5f) else t.border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            val nextDeload = !wk.isDeload
                                            val baseCleanDays = normalizedDays()
                                            val updatedWeeks = activeWeeks.map { item ->
                                                if (item.weekNumber != wk.weekNumber) item
                                                else item.copy(
                                                    isDeload = nextDeload,
                                                    days = item.days.mapIndexed { idx, d ->
                                                        val sourceExercises = baseCleanDays.getOrNull(idx)?.exercises ?: d.exercises
                                                        d.copy(
                                                            exercises = MesocycleGenerator.normalizeExercises(
                                                                exercises = sourceExercises,
                                                                isDeload = nextDeload
                                                            )
                                                        )
                                                    }
                                                )
                                            }
                                            weeksState = updatedWeeks
                                            val keysForWeek = wk.days.indices.map { idx ->
                                                MesocycleGenerator.weekDayKey(wk.weekNumber, idx)
                                            }.toSet()
                                            customizedKeys = customizedKeys + keysForWeek
                                        }
                                ) {
                                    Text(
                                        text = if (wk.isDeload) "Scarico ✓" else "Segna scarico",
                                        color = if (wk.isDeload) t.warn else t.muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (weekHasCustom) {
                                Text(
                                    text = "Ripristina Settimana ${wk.weekNumber} ai valori base",
                                    color = t.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        val keysForWeek = wk.days.indices.map { idx ->
                                            MesocycleGenerator.weekDayKey(wk.weekNumber, idx)
                                        }.toSet()
                                        customizedKeys = customizedKeys - keysForWeek
                                        syncWeeksForStep3()
                                        onMessage("Settimana ${wk.weekNumber} ripristinata.")
                                    }
                                )
                            }

                            wk.days.forEachIndexed { dayIdx, day ->
                                val totalSets = day.exercises.sumOf { it.setsCount }
                                val isDayCustom = MesocycleGenerator.weekDayKey(wk.weekNumber, dayIdx) in customizedKeys
                                val previewLine = day.exercises.take(3).joinToString(" · ") {
                                    "${it.name} ${it.setsCount}×${it.repsSpec}"
                                } + if (day.exercises.size > 3) " · +${day.exercises.size - 3}" else ""

                                Surface(
                                    shape = RoundedCornerShape(t.inputRadius),
                                    color = t.surface2,
                                    border = if (isDayCustom) BorderStroke(1.dp, t.accent.copy(alpha = 0.55f)) else null,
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
                                                if (isDayCustom) {
                                                    Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                                        Text(
                                                            text = "Personalizzata",
                                                            color = t.accentSoftFg,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${day.exercises.size} es. · $totalSets serie",
                                                color = t.muted,
                                                fontSize = 11.sp
                                            )
                                            if (previewLine.isNotBlank()) {
                                                Text(
                                                    text = previewLine,
                                                    color = t.muted,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        OmniFitPillButton(
                                            text = "Personalizza",
                                            onClick = {
                                                editingWeekTarget = WeekDayEditTarget(
                                                    weekNumber = wk.weekNumber,
                                                    dayIndex = dayIdx,
                                                    day = day
                                                )
                                            },
                                            primary = false,
                                            soft = isDayCustom
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OmniFitPillButton(
                            text = "← Sedute Base",
                            onClick = { step = 2 },
                            primary = false
                        )
                        OmniFitPillButton(
                            text = if (existing == null) "Crea Scheda" else "Salva Scheda",
                            onClick = { saveMultiWeekScheda() },
                            primary = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    // Per-week day customization modal Dialog
    editingWeekTarget?.let { target ->
        WeekDayCustomizeDialog(
            weekNumber = target.weekNumber,
            totalWeeks = durationWeeks,
            day = target.day,
            importableTemplates = importableTemplates,
            catalog = catalog,
            effortScale = effortScale,
            onDismiss = { editingWeekTarget = null },
            onCreateCustomCatalog = onCreateCustomCatalog,
            onDeleteCustomCatalog = onDeleteCustomCatalog,
            onMessage = onMessage,
            onSaveOnlyThisWeek = { updatedExercises ->
                weeksState = weeksState.map { wk ->
                    if (wk.weekNumber != target.weekNumber) wk
                    else wk.copy(
                        days = wk.days.mapIndexed { idx, d ->
                            if (idx == target.dayIndex) {
                                d.copy(exercises = MesocycleGenerator.normalizeExercises(updatedExercises, isDeload = false))
                            } else d
                        }
                    )
                }
                customizedKeys = customizedKeys + MesocycleGenerator.weekDayKey(target.weekNumber, target.dayIndex)
                editingWeekTarget = null
                onMessage("Personalizzata solo Settimana ${target.weekNumber} (${target.day.name}).")
            },
            onSaveFromThisWeekOnwards = { updatedExercises ->
                val newKeys = mutableSetOf<String>()
                weeksState = weeksState.map { wk ->
                    if (wk.weekNumber < target.weekNumber) {
                        wk
                    } else {
                        newKeys += MesocycleGenerator.weekDayKey(wk.weekNumber, target.dayIndex)
                        val applyAutoDeload = deloadLastWeek && wk.isDeload && wk.weekNumber > target.weekNumber
                        wk.copy(
                            days = wk.days.mapIndexed { idx, d ->
                                if (idx == target.dayIndex) {
                                    d.copy(
                                        exercises = MesocycleGenerator.normalizeExercises(
                                            exercises = updatedExercises,
                                            isDeload = applyAutoDeload
                                        )
                                    )
                                } else d
                            }
                        )
                    }
                }
                customizedKeys = customizedKeys + newKeys
                editingWeekTarget = null
                onMessage("Applicato da Settimana ${target.weekNumber} a $durationWeeks (${target.day.name}).")
            }
        )
    }
}

@Composable
private fun WeekDayCustomizeDialog(
    weekNumber: Int,
    totalWeeks: Int,
    day: WorkoutDayTemplate,
    importableTemplates: List<WorkoutDayTemplate>,
    catalog: List<CatalogExercise>,
    effortScale: EffortScale,
    onDismiss: () -> Unit,
    onCreateCustomCatalog: (CatalogExercise) -> Unit,
    onDeleteCustomCatalog: (String) -> Unit,
    onMessage: (String) -> Unit,
    onSaveOnlyThisWeek: (List<ProgramExercise>) -> Unit,
    onSaveFromThisWeekOnwards: (List<ProgramExercise>) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var draftExercises by remember(weekNumber, day.id) { mutableStateOf(day.exercises) }
    var editorHandle by remember { mutableStateOf<WorkoutEditorHandle?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(t.cardRadius),
            color = t.surface,
            border = BorderStroke(1.dp, t.border),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settimana $weekNumber · ${day.name}",
                            color = t.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Modifica serie, ripetizioni, esercizi o note",
                            color = t.muted,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = t.muted)
                    }
                }

                HorizontalDivider(color = t.border, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    WorkoutExerciseEditor(
                        exercises = draftExercises,
                        catalog = catalog,
                        effortScale = effortScale,
                        initialMode = ExerciseEditorMode.CARD,
                        singleTemplatesToImport = importableTemplates,
                        onExercisesChange = { draftExercises = it },
                        onCreateCustomCatalog = onCreateCustomCatalog,
                        onDeleteCustomCatalog = onDeleteCustomCatalog,
                        onMessage = onMessage,
                        onRegisterCommitHandle = { editorHandle = it }
                    )
                }

                HorizontalDivider(color = t.border, thickness = 1.dp)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OmniFitPillButton(
                        text = "Salva solo Sett. $weekNumber",
                        onClick = {
                            val committed = editorHandle?.commitPendingKeep() ?: draftExercises
                            if (committed.isEmpty()) {
                                onMessage("Tieni almeno un esercizio.")
                                return@OmniFitPillButton
                            }
                            onSaveOnlyThisWeek(committed)
                        },
                        primary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (weekNumber < totalWeeks) {
                        OmniFitPillButton(
                            text = "Applica da Sett. $weekNumber a $totalWeeks",
                            onClick = {
                                val committed = editorHandle?.commitPendingKeep() ?: draftExercises
                                if (committed.isEmpty()) {
                                    onMessage("Tieni almeno un esercizio.")
                                    return@OmniFitPillButton
                                }
                                onSaveFromThisWeekOnwards(committed)
                            },
                            primary = false,
                            soft = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MesocycleSingleWeekDayEditorScreen(
    mesocycle: Mesocycle,
    weekNumber: Int,
    day: WorkoutDayTemplate,
    singleTemplates: List<WorkoutDayTemplate>,
    catalog: List<CatalogExercise>,
    effortScale: EffortScale,
    onBack: () -> Unit,
    onSave: (WorkoutDayTemplate) -> Unit,
    onCreateCustomCatalog: (CatalogExercise) -> Unit,
    onDeleteCustomCatalog: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var title by remember { mutableStateOf(day.name) }
    var warmup by remember { mutableStateOf(day.warmupNote) }
    var exercises by remember { mutableStateOf(day.exercises) }
    var editorHandle by remember { mutableStateOf<WorkoutEditorHandle?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.background)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro", tint = t.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mesocycle.hasWeeks) "Modifica solo Sett. $weekNumber" else "Modifica seduta",
                    color = t.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (mesocycle.hasWeeks) "${mesocycle.name} · Altre settimane invariate" else mesocycle.name,
                    color = t.muted,
                    fontSize = 11.sp
                )
            }
            OmniFitPillButton(
                text = "Salva",
                onClick = {
                    val committed = editorHandle?.commitPendingKeep() ?: exercises
                    if (committed.isEmpty()) {
                        onMessage("Tieni almeno un esercizio.")
                        return@OmniFitPillButton
                    }
                    onSave(
                        day.copy(
                            name = title.trim().ifBlank { day.name },
                            warmupNote = warmup.trim(),
                            exercises = committed
                        )
                    )
                },
                primary = true
            )
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OmniFitCard {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titolo seduta") },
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
                OutlinedTextField(
                    value = warmup,
                    onValueChange = { warmup = it },
                    label = { Text("Riscaldamento / nota seduta (opzionale)") },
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
            OmniFitCard {
                WorkoutExerciseEditor(
                    exercises = exercises,
                    catalog = catalog,
                    effortScale = effortScale,
                    initialMode = ExerciseEditorMode.CARD,
                    singleTemplatesToImport = singleTemplates,
                    onExercisesChange = { exercises = it },
                    onCreateCustomCatalog = onCreateCustomCatalog,
                    onDeleteCustomCatalog = onDeleteCustomCatalog,
                    onMessage = onMessage,
                    onRegisterCommitHandle = { editorHandle = it }
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun HistorySafeDeleteDialog(
    kindLabel: String,
    title: String,
    onDismiss: () -> Unit,
    onDeleteKeepLogs: () -> Unit,
    onDeleteWithLogs: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.surface,
        title = { Text("Elimina $kindLabel", color = t.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Vuoi eliminare \"$title\"? Scegli come gestire i vecchi allenamenti:",
                    color = t.muted,
                    fontSize = 13.sp
                )
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.surface2,
                    border = BorderStroke(1.dp, t.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(t.inputRadius))
                        .clickable(onClick = onDeleteKeepLogs)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Elimina solo $kindLabel", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Storico, diario e 1RM restano al sicuro.", color = t.muted, fontSize = 11.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.errBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(t.inputRadius))
                        .clickable(onClick = onDeleteWithLogs)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Elimina anche eventuali log collegati", color = t.err, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Rimozione definitiva (solo per test).", color = t.err.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla", color = t.muted)
            }
        }
    )
}
