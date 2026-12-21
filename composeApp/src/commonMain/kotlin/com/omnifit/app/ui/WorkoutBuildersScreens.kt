package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.omnifit.shared.domain.SplitPreset
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import kotlinx.datetime.Clock

@Composable
fun SingleWorkoutEditorScreen(
    existing: WorkoutDayTemplate?,
    catalog: List<CatalogExercise>,
    effortScale: EffortScale,
    onBack: () -> Unit,
    onSave: (WorkoutDayTemplate) -> Unit,
    onCreateCustomCatalog: (CatalogExercise) -> Unit,
    onDeleteCustomCatalog: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var title by remember { mutableStateOf(existing?.name.orEmpty()) }
    var warmup by remember { mutableStateOf(existing?.warmupNote.orEmpty()) }
    var exercises by remember { mutableStateOf(existing?.exercises.orEmpty()) }
    var editorHandle by remember { mutableStateOf<WorkoutEditorHandle?>(null) }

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
                    text = if (existing == null) "Nuova Scheda Singola" else "Modifica Scheda",
                    color = t.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Card Guidato ↔ Testo Keep · Salvataggio in 1 tap",
                    color = t.muted,
                    fontSize = 11.sp
                )
            }
            OmniFitPillButton(
                text = "Salva",
                onClick = {
                    val committed = editorHandle?.commitPendingKeep() ?: exercises
                    if (committed.isEmpty()) {
                        onMessage("Aggiungi almeno un esercizio.")
                        return@OmniFitPillButton
                    }
                    val now = Clock.System.now().toEpochMilliseconds()
                    val finalTitle = title.trim().ifBlank { "Scheda (${committed.size} es.)" }
                    onSave(
                        WorkoutDayTemplate(
                            id = existing?.id ?: slugifyId("single", finalTitle, now),
                            name = finalTitle,
                            source = existing?.source ?: WorkoutSource.PERSONAL,
                            exercises = committed,
                            dayCode = existing?.dayCode ?: "A",
                            warmupNote = warmup.trim()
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
                    label = { Text("Nome scheda") },
                    placeholder = { Text("Es. Full Body Casa") },
                    singleLine = true,
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = warmup,
                    onValueChange = { warmup = it },
                    label = { Text("Riscaldamento / nota scheda (opzionale)") },
                    placeholder = { Text("Es. 5 min mobilità spalle e anche") },
                    singleLine = true,
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OmniFitCard {
                WorkoutExerciseEditor(
                    exercises = exercises,
                    catalog = catalog,
                    effortScale = effortScale,
                    initialMode = if (existing == null) ExerciseEditorMode.KEEP else ExerciseEditorMode.CARD,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MesocycleWizardScreen(
    existing: Mesocycle?,
    singleTemplates: List<WorkoutDayTemplate>,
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
    var title by remember { mutableStateOf(existing?.name ?: "Nuovo Mesociclo") }
    var durationWeeks by remember { mutableIntStateOf(existing?.weeks?.size ?: 6) }
    var splitPreset by remember {
        mutableStateOf(
            SplitPreset.entries.firstOrNull { it.label == existing?.splitName } ?: SplitPreset.ABA
        )
    }
    var deloadLastWeek by remember { mutableStateOf(existing?.deloadLastWeek ?: true) }
    var templateDays by remember {
        mutableStateOf(
            existing?.templateDays?.takeIf { it.isNotEmpty() }
                ?: MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.ABA)
        )
    }
    var selectedDayIdx by remember { mutableIntStateOf(0) }
    var activeEditorHandle by remember { mutableStateOf<WorkoutEditorHandle?>(null) }

    fun commitActiveDay() {
        val handle = activeEditorHandle ?: return
        val currentIdx = selectedDayIdx.coerceIn(0, templateDays.lastIndex)
        val committed = handle.commitPendingKeep()
        templateDays = templateDays.mapIndexed { idx, day ->
            if (idx == currentIdx) day.copy(exercises = committed) else day
        }
    }

    PlatformBackHandler(enabled = step > 1) {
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
            Text(
                text = if (existing == null) "Nuovo Mesociclo" else "Modifica Mesociclo",
                color = t.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OmniFitSegmentedRow(
                options = listOf("1. Struttura", "2. Sedute Tipo", "3. Riepilogo"),
                selectedIndex = step - 1,
                onSelect = { idx ->
                    val target = idx + 1
                    if (step == 2) commitActiveDay()
                    if (target == 3 && templateDays.all { it.exercises.isEmpty() }) {
                        onMessage("Inserisci almeno un esercizio in una seduta.")
                        return@OmniFitSegmentedRow
                    }
                    step = target
                }
            )

            when (step) {
                1 -> {
                    OmniFitCard {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Nome mesociclo") },
                            singleLine = true,
                            shape = RoundedCornerShape(t.inputRadius),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OmniFitSectionLabel("Durata (settimane)")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(4, 6, 8).forEach { w ->
                                OmniFitPillButton(
                                    text = "$w sett",
                                    onClick = { durationWeeks = w },
                                    primary = durationWeeks == w,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = durationWeeks.toString(),
                                onValueChange = { raw ->
                                    raw.toIntOrNull()?.let { durationWeeks = it.coerceIn(2, 16) }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(t.inputRadius),
                                colors = fieldColors,
                                modifier = Modifier.width(64.dp)
                            )
                        }

                        OmniFitSectionLabel("Modello Sedute")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SplitPreset.entries.forEach { preset ->
                                OmniFitPillButton(
                                    text = preset.label,
                                    onClick = {
                                        splitPreset = preset
                                        if (preset != SplitPreset.CUSTOM) {
                                            templateDays = MesocycleGenerator.defaultTemplateDaysForSplit(preset)
                                        } else if (templateDays.isEmpty()) {
                                            templateDays = MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.CUSTOM)
                                        }
                                        selectedDayIdx = 0
                                    },
                                    primary = splitPreset == preset
                                )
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sedute tipo (rinominabili)", color = t.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    if (splitPreset == SplitPreset.CUSTOM) {
                                        Text(
                                            text = "+ Aggiungi seduta",
                                            color = t.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable {
                                                val code = ('A' + templateDays.size).toString()
                                                templateDays = templateDays + WorkoutDayTemplate(
                                                    id = "tpl_${code.lowercase()}_${Clock.System.now().toEpochMilliseconds()}",
                                                    name = "Seduta $code",
                                                    dayCode = code
                                                )
                                            }
                                        )
                                    }
                                }

                                templateDays.forEachIndexed { idx, day ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = day.dayCode,
                                                color = t.accentSoftFg,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = day.name,
                                            onValueChange = { raw ->
                                                templateDays = templateDays.mapIndexed { i, d ->
                                                    if (i == idx) d.copy(name = raw) else d
                                                }
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(t.inputRadius),
                                            colors = fieldColors,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (splitPreset == SplitPreset.CUSTOM && templateDays.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    templateDays = templateDays
                                                        .filterIndexed { i, _ -> i != idx }
                                                        .mapIndexed { i, d -> d.copy(dayCode = ('A' + i).toString()) }
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Rimuovi", tint = t.err)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deloadLastWeek = !deloadLastWeek },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = deloadLastWeek,
                                onCheckedChange = { deloadLastWeek = it },
                                colors = CheckboxDefaults.colors(checkedColor = t.accent, checkmarkColor = t.accentFg)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Scarico automatico ultima settimana", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Riduce automaticamente di 1 serie ogni esercizio nella Sett. $durationWeeks",
                                    color = t.muted,
                                    fontSize = 11.sp
                                )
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templateDays.forEachIndexed { idx, td ->
                            OmniFitPillButton(
                                text = "Seduta ${td.dayCode} (${td.exercises.size})",
                                onClick = {
                                    commitActiveDay()
                                    selectedDayIdx = idx
                                },
                                primary = idx == safeIdx
                            )
                        }
                    }

                    OmniFitCard {
                        Text(curDay.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        androidx.compose.runtime.key(curDay.id) {
                            WorkoutExerciseEditor(
                                exercises = curDay.exercises,
                                catalog = catalog,
                                effortScale = effortScale,
                                initialMode = if (curDay.exercises.isEmpty()) ExerciseEditorMode.KEEP else ExerciseEditorMode.CARD,
                                singleTemplatesToImport = singleTemplates,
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
                            text = "← Indietro",
                            onClick = {
                                commitActiveDay()
                                step = 1
                            },
                            primary = false
                        )
                        OmniFitPillButton(
                            text = "Avanti: Riepilogo →",
                            onClick = {
                                commitActiveDay()
                                if (templateDays.all { it.exercises.isEmpty() }) {
                                    onMessage("Inserisci almeno un esercizio in una seduta.")
                                    return@OmniFitPillButton
                                }
                                step = 3
                            },
                            primary = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    val previewWeeks = remember(durationWeeks, templateDays, deloadLastWeek) {
                        MesocycleGenerator.generateWeeks(durationWeeks, templateDays, deloadLastWeek)
                    }

                    Surface(
                        shape = RoundedCornerShape(t.cardRadius),
                        color = t.accentSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(title.ifBlank { "Mesociclo ${splitPreset.label}" }, color = t.accentSoftFg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = "$durationWeeks settimane · ${splitPreset.label} · ${templateDays.size} sedute tipo" +
                                    if (deloadLastWeek) " · Scarico finale" else "",
                                color = t.accentSoftFg.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        previewWeeks.forEach { wk ->
                            OmniFitCard(tonal = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Settimana ${wk.weekNumber}", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Surface(
                                        color = if (wk.isDeload) t.warnBg else t.surface,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (wk.isDeload) "Scarico (-1 serie)" else "Progressione",
                                            color = if (wk.isDeload) t.warn else t.muted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    wk.days.forEach { d ->
                                        val totalSets = d.exercises.sumOf { it.setsCount }
                                        Surface(color = t.surface, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = "${d.dayCode}: ${d.exercises.size} es. ($totalSets serie)",
                                                color = t.text,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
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
                            text = "← Modifica",
                            onClick = { step = 2 },
                            primary = false
                        )
                        OmniFitPillButton(
                            text = if (existing == null) "Crea Mesociclo" else "Salva Mesociclo",
                            onClick = {
                                val now = Clock.System.now().toEpochMilliseconds()
                                val finalName = title.trim().ifBlank { "Mesociclo ${splitPreset.label}" }
                                onSave(
                                    Mesocycle(
                                        id = existing?.id ?: slugifyId("meso", finalName, now),
                                        name = finalName,
                                        source = existing?.source ?: WorkoutSource.PERSONAL,
                                        weeks = previewWeeks,
                                        isActive = true,
                                        createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                                        splitName = splitPreset.label,
                                        deloadLastWeek = deloadLastWeek,
                                        templateDays = templateDays,
                                        selectedWeek = 1
                                    )
                                )
                            },
                            primary = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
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
                Text("Modifica solo Sett. $weekNumber", color = t.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("${mesocycle.name} · Altre settimane invariate", color = t.muted, fontSize = 11.sp)
            }
            OmniFitPillButton(
                text = "Salva",
                onClick = {
                    val committed = editorHandle?.commitPendingKeep() ?: exercises
                    if (committed.isEmpty()) {
                        onMessage("Tieni almeno un esercizio.")
                        return@OmniFitPillButton
                    }
                    onSave(day.copy(name = title.trim().ifBlank { day.name }, exercises = committed))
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
