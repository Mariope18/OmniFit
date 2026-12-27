package com.omnifit.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnifit.app.platform.PlatformBackHandler
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.shared.domain.CatalogMatcher
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.KeepWorkoutParser
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import kotlinx.datetime.Clock

enum class ExerciseEditorMode {
    CARD,
    KEEP
}

class WorkoutEditorHandle(
    val commitPendingKeep: () -> List<ProgramExercise>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutExerciseEditor(
    exercises: List<ProgramExercise>,
    catalog: List<CatalogExercise>,
    effortScale: EffortScale,
    initialMode: ExerciseEditorMode,
    singleTemplatesToImport: List<WorkoutDayTemplate> = emptyList(),
    copyFromDayA: WorkoutDayTemplate? = null,
    onExercisesChange: (List<ProgramExercise>) -> Unit,
    onCreateCustomCatalog: (CatalogExercise) -> Unit,
    onDeleteCustomCatalog: (String) -> Unit,
    onMessage: (String) -> Unit,
    onRegisterCommitHandle: (WorkoutEditorHandle) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val clipboard = LocalClipboardManager.current

    var mode by remember { mutableStateOf(initialMode) }
    var keepText by remember {
        mutableStateOf(
            if (exercises.isNotEmpty()) KeepWorkoutParser.serializeToKeepText(exercises, effortScale)
            else ""
        )
    }
    var keepDirty by remember { mutableStateOf(false) }
    var showKeepGuide by remember { mutableStateOf(false) }

    var showCatalog by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var catSearch by remember { mutableStateOf("") }
    var catMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var catSubGroup by remember { mutableStateOf<MuscleSubGroup?>(null) }
    var catEquipment by remember { mutableStateOf<EquipmentType?>(null) }
    var showCustomForm by remember { mutableStateOf(false) }
    var lastAddedName by remember { mutableStateOf<String?>(null) }

    var cxName by remember { mutableStateOf("") }
    var cxMuscle by remember { mutableStateOf(MuscleGroup.PETTO) }
    var cxSubGroup by remember { mutableStateOf<MuscleSubGroup?>(null) }
    var cxEquip by remember { mutableStateOf(EquipmentType.MANUBRI) }
    var cxTimed by remember { mutableStateOf(false) }
    var cxUni by remember { mutableStateOf(false) }

    fun normalizeSupersetTail(list: List<ProgramExercise>): List<ProgramExercise> =
        list.mapIndexed { idx, ex ->
            if (idx == list.lastIndex && ex.supersetWithNext) ex.copy(supersetWithNext = false) else ex
        }

    fun commitKeepTextToExercises(registerNewInCatalog: Boolean = true): List<ProgramExercise> {
        if (mode != ExerciseEditorMode.KEEP || (!keepDirty && exercises.isNotEmpty())) {
            return normalizeSupersetTail(exercises)
        }
        val parsed = KeepWorkoutParser.parseKeepText(keepText, catalog)
        if (parsed.isEmpty()) return emptyList()
        val now = Clock.System.now().toEpochMilliseconds()
        val built = parsed.mapIndexed { idx, p ->
            var finalCatalogId = p.catalogId
            if (registerNewInCatalog && finalCatalogId == null && p.name.isNotBlank()) {
                val customId = slugifyId("cx", p.name, now + idx)
                val newCat = CatalogExercise(
                    id = customId,
                    name = p.name,
                    muscleGroup = MuscleGroup.PETTO,
                    equipment = if (p.isBodyweight) EquipmentType.CORPO_LIBERO else EquipmentType.ALTRO,
                    isUnilateral = p.isUnilateral,
                    isTimed = p.isTimed,
                    isBodyweight = p.isBodyweight,
                    isCustom = true
                )
                onCreateCustomCatalog(newCat)
                finalCatalogId = customId
            }
            p.toProgramExercise(id = "ex_${now}_$idx").copy(catalogId = finalCatalogId)
        }
        val normalized = normalizeSupersetTail(built)
        onExercisesChange(normalized)
        keepDirty = false
        return normalized
    }

    onRegisterCommitHandle(
        WorkoutEditorHandle(
            commitPendingKeep = { commitKeepTextToExercises(registerNewInCatalog = true) }
        )
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = t.accent,
        unfocusedBorderColor = t.border,
        focusedTextColor = t.text,
        unfocusedTextColor = t.text,
        focusedLabelColor = t.accent,
        unfocusedLabelColor = t.muted,
        cursorColor = t.accent,
        focusedContainerColor = t.surface,
        unfocusedContainerColor = t.surface
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Bidirectional Card <-> Testo Keep switcher
        OmniFitSegmentedRow(
            options = listOf("Card (Guidato)", "Testo Keep"),
            selectedIndex = if (mode == ExerciseEditorMode.KEEP) 1 else 0,
            onSelect = { idx ->
                val next = if (idx == 1) ExerciseEditorMode.KEEP else ExerciseEditorMode.CARD
                if (next == mode) return@OmniFitSegmentedRow
                if (next == ExerciseEditorMode.KEEP) {
                    keepText = if (exercises.isNotEmpty()) {
                        KeepWorkoutParser.serializeToKeepText(exercises, effortScale)
                    } else {
                        ""
                    }
                    keepDirty = false
                    mode = ExerciseEditorMode.KEEP
                } else {
                    commitKeepTextToExercises(registerNewInCatalog = true)
                    mode = ExerciseEditorMode.CARD
                }
            }
        )

        if (mode == ExerciseEditorMode.KEEP) {
            val parsedPreview = remember(keepText, catalog) {
                KeepWorkoutParser.parseKeepText(keepText, catalog)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Un esercizio per riga",
                    color = t.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { showKeepGuide = true },
                    shape = RoundedCornerShape(999.dp),
                    color = t.surface2,
                    border = BorderStroke(1.dp, t.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Come scrivere la scheda",
                            tint = t.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Come scrivere",
                            color = t.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = keepText,
                onValueChange = {
                    keepText = it
                    keepDirty = true
                },
                placeholder = {
                    Text(
                        text = "Scrivi o incolla qui i tuoi esercizi...",
                        color = t.muted.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                },
                minLines = 6,
                maxLines = 12,
                shape = RoundedCornerShape(t.inputRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = t.accent,
                    unfocusedBorderColor = t.border,
                    focusedTextColor = t.text,
                    unfocusedTextColor = t.text,
                    cursorColor = t.accent,
                    focusedContainerColor = t.surface2,
                    unfocusedContainerColor = t.surface2
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniFitPillButton(
                    text = "Copia testo",
                    onClick = {
                        clipboard.setText(AnnotatedString(keepText))
                        onMessage("Testo copiato per Keep / WhatsApp!")
                    },
                    primary = false,
                    enabled = keepText.isNotBlank(),
                    modifier = Modifier.weight(1f)
                )
                OmniFitPillButton(
                    text = "Passa alle Card",
                    onClick = {
                        val built = commitKeepTextToExercises(registerNewInCatalog = true)
                        if (built.isEmpty()) {
                            onMessage("Scrivi almeno un esercizio.")
                        } else {
                            mode = ExerciseEditorMode.CARD
                        }
                    },
                    primary = false,
                    soft = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OmniFitSectionLabel("Anteprima riconosciuta (${parsedPreview.size})")
            if (parsedPreview.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.surface2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Scrivi almeno una riga per vedere l'anteprima strutturata.",
                        color = t.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    parsedPreview.forEachIndexed { idx, p ->
                        val prevSS = idx > 0 && parsedPreview[idx - 1].supersetWithNext
                        val linked = prevSS || p.supersetWithNext
                        val chips = buildList {
                            add(if (p.repsSpec.contains('/')) p.repsSpec else "${p.setsCount}×${p.repsSpec}")
                            if (p.isBodyweight) add("BW")
                            if (p.isTimed) add("sec")
                            p.rirTarget?.let { rir ->
                                val disp = EffortScaleConverter.toDisplayValue(rir, effortScale)
                                add("${effortScale.name} ${EffortScaleConverter.formatEffortNumber(disp)}")
                            }
                            p.tempo?.let { add(it) }
                            add("rec ${fmtRestLabel(p.restSec)}")
                            p.previousWeightHintKg?.let { add("rif ${fmtIt(it, 2)} kg") }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            if (linked) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .heightIn(min = 56.dp)
                                        .background(t.accent, RoundedCornerShape(2.dp))
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = if (linked) 8.dp else 0.dp),
                                shape = RoundedCornerShape(t.inputRadius),
                                color = t.surface2,
                                border = BorderStroke(1.dp, if (linked) t.accent else t.border)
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
                                        Text(
                                            text = (if (prevSS) "+ " else "") + p.name,
                                            color = t.text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (p.supersetWithNext) {
                                            Surface(color = t.accentSoft, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    text = "SS",
                                                    color = t.accentSoftFg,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        chips.forEach { chip ->
                                            Surface(color = t.surface, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = chip,
                                                    color = t.text,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (p.matchedCatalog != null) {
                                                "✓ Catalogo: ${p.matchedCatalog!!.name}"
                                            } else {
                                                "+ Nuovo nel catalogo"
                                            },
                                            color = if (p.matchedCatalog != null) t.ok else t.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (p.note.isNotBlank()) {
                                            Text(
                                                text = "\"${p.note}\"",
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
            }
        } else {
            // Action chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniFitPillButton(
                    text = "+ Dal Catalogo",
                    onClick = {
                        showCatalog = !showCatalog
                        showImport = false
                        lastAddedName = null
                    },
                    primary = showCatalog,
                    soft = !showCatalog
                )
                if (singleTemplatesToImport.isNotEmpty()) {
                    OmniFitPillButton(
                        text = "+ Importa Scheda",
                        onClick = {
                            showImport = !showImport
                            showCatalog = false
                        },
                        primary = showImport
                    )
                }
                if (copyFromDayA != null && copyFromDayA.exercises.isNotEmpty()) {
                    val copySourceLabel = copyFromDayA.name.trim().ifBlank { "Giorno 1" }
                    OmniFitPillButton(
                        text = "+ Copia da $copySourceLabel",
                        onClick = {
                            val now = Clock.System.now().toEpochMilliseconds()
                            val copied = copyFromDayA.exercises.mapIndexed { i, ex ->
                                ex.copy(id = "copya_${now}_$i")
                            }
                            onExercisesChange(normalizeSupersetTail(exercises + copied))
                            onMessage("Esercizi copiati da $copySourceLabel!")
                        },
                        primary = false
                    )
                }
            }

            // Catalog Picker Modal Dialog (isolated scroll + exclusive + Nuovo view)
            if (showCatalog) {
                val filteredCatalog = remember(catalog, catSearch, catMuscle, catSubGroup, catEquipment) {
                    CatalogMatcher.filterCatalog(
                        catalog = catalog,
                        query = catSearch,
                        muscleGroup = catMuscle,
                        subGroup = catSubGroup,
                        equipment = catEquipment
                    )
                }

                Dialog(
                    onDismissRequest = {
                        if (showCustomForm) {
                            showCustomForm = false
                        } else {
                            showCatalog = false
                            lastAddedName = null
                        }
                    },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    PlatformBackHandler(enabled = showCustomForm) {
                        showCustomForm = false
                    }

                    Surface(
                        shape = RoundedCornerShape(t.cardRadius),
                        color = t.surface,
                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.84f)
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top bar: toggles between "+ Nuovo" and "← Torna al catalogo"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showCustomForm) "Nuovo esercizio" else "Catalogo Esercizi",
                                    color = t.text,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OmniFitPillButton(
                                        text = if (showCustomForm) "← Torna al catalogo" else "+ Nuovo",
                                        onClick = { showCustomForm = !showCustomForm },
                                        primary = false,
                                        soft = true
                                    )
                                    IconButton(
                                        onClick = {
                                            showCustomForm = false
                                            showCatalog = false
                                            lastAddedName = null
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = t.muted)
                                    }
                                }
                            }

                            if (showCustomForm) {
                                // Exclusive custom exercise creation view (catalog list hidden underneath)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Crea un esercizio personalizzato nel tuo catalogo e aggiungilo subito alla scheda.",
                                        color = t.muted,
                                        fontSize = 12.sp
                                    )
                                    OutlinedTextField(
                                        value = cxName,
                                        onValueChange = { cxName = it },
                                        label = { Text("Nome esercizio", fontSize = 12.sp) },
                                        placeholder = { Text("Es. Affondi camminati", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(t.inputRadius),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OmniFitSectionLabel("Gruppo muscolare")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MuscleGroup.entries.forEach { m ->
                                                FilterChipPill(
                                                    label = m.label,
                                                    selected = cxMuscle == m,
                                                    onClick = {
                                                        cxMuscle = m
                                                        val subs = m.subGroups()
                                                        cxSubGroup = if (cxSubGroup in subs) cxSubGroup else subs.firstOrNull()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    val cxSubOptions = cxMuscle.subGroups()
                                    if (cxSubOptions.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OmniFitSectionLabel("Sotto-gruppo")
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                cxSubOptions.forEach { sg ->
                                                    FilterChipPill(
                                                        label = sg.label,
                                                        selected = cxSubGroup == sg,
                                                        onClick = { cxSubGroup = sg }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OmniFitSectionLabel("Attrezzatura")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                EquipmentType.BILANCIERE,
                                                EquipmentType.MANUBRI,
                                                EquipmentType.MACCHINE,
                                                EquipmentType.CAVI,
                                                EquipmentType.CORPO_LIBERO,
                                                EquipmentType.KETTLEBELL,
                                                EquipmentType.ELASTICI
                                            ).forEach { eq ->
                                                FilterChipPill(
                                                    label = eq.label,
                                                    selected = cxEquip == eq,
                                                    onClick = { cxEquip = eq }
                                                )
                                            }
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OmniFitSectionLabel("Tipo di conteggio")
                                        OmniFitSegmentedRow(
                                            options = listOf("Reps", "Tempo (sec)"),
                                            selectedIndex = if (cxTimed) 1 else 0,
                                            onSelect = { cxTimed = it == 1 }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { cxUni = !cxUni }
                                    ) {
                                        Checkbox(
                                            checked = cxUni,
                                            onCheckedChange = { cxUni = it },
                                            colors = CheckboxDefaults.colors(checkedColor = t.accent, checkmarkColor = t.accentFg)
                                        )
                                        Text("Unilaterale (Dx / Sx)", color = t.text, fontSize = 13.sp)
                                    }
                                    OmniFitPillButton(
                                        text = "Salva e aggiungi alla scheda",
                                        onClick = {
                                            val clean = cxName.trim()
                                            if (clean.isEmpty()) {
                                                onMessage("Inserisci il nome dell'esercizio.")
                                                return@OmniFitPillButton
                                            }
                                            val now = Clock.System.now().toEpochMilliseconds()
                                            val newCat = CatalogExercise(
                                                id = slugifyId("cx", clean, now),
                                                name = clean,
                                                muscleGroup = cxMuscle,
                                                subGroup = cxSubGroup?.takeIf { it.parent == cxMuscle },
                                                equipment = cxEquip,
                                                isUnilateral = cxUni,
                                                isTimed = cxTimed,
                                                isBodyweight = cxEquip == EquipmentType.CORPO_LIBERO,
                                                isCustom = true
                                            )
                                            onCreateCustomCatalog(newCat)
                                            val newEx = programExerciseFromCatalog(newCat, now)
                                            onExercisesChange(normalizeSupersetTail(exercises + newEx))
                                            lastAddedName = clean
                                            cxName = ""
                                            showCustomForm = false
                                            onMessage("$clean creato e aggiunto!")
                                        },
                                        primary = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                // Catalog browse & pick view with unified filters and isolated LazyColumn
                                CatalogFilterBar(
                                    searchQuery = catSearch,
                                    onSearchQueryChange = { catSearch = it },
                                    selectedMuscle = catMuscle,
                                    onSelectMuscle = { catMuscle = it },
                                    selectedSubGroup = catSubGroup,
                                    onSelectSubGroup = { catSubGroup = it },
                                    selectedEquipment = catEquipment,
                                    onSelectEquipment = { catEquipment = it },
                                    resultCount = filteredCatalog.size
                                )

                                // Immediate visual confirmation inside Dialog (above the list)
                                lastAddedName?.let { added ->
                                    Surface(
                                        color = t.okBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, t.ok.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "✓ Aggiunto alla seduta: $added",
                                            color = t.ok,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }

                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filteredCatalog, key = { it.id }) { cat ->
                                        val countInSession = exercises.count {
                                            it.catalogId == cat.id || it.name.equals(cat.name, ignoreCase = true)
                                        }
                                        val isAdded = countInSession > 0

                                        Surface(
                                            shape = RoundedCornerShape(t.inputRadius),
                                            color = t.surface2,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isAdded) t.ok.copy(alpha = 0.65f) else t.border
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                            text = cat.name + if (cat.isCustom) " · tuo" else "",
                                                            color = t.text,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (isAdded) {
                                                            Surface(color = t.okBg, shape = RoundedCornerShape(999.dp)) {
                                                                Text(
                                                                    text = if (countInSession == 1) "✓ Aggiunto" else "✓ ×$countInSession",
                                                                    color = t.ok,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "${cat.groupSummaryLabel()} · ${cat.equipment.label}" +
                                                            (if (cat.isUnilateral) " · Dx/Sx" else "") +
                                                            (if (cat.isTimed) " · Tempo" else ""),
                                                        color = t.muted,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (cat.isCustom) {
                                                        IconButton(
                                                            onClick = {
                                                                onDeleteCustomCatalog(cat.id)
                                                                onMessage("Esercizio personalizzato eliminato.")
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = t.err, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    OmniFitPillButton(
                                                        text = if (isAdded) "+1" else "+",
                                                        onClick = {
                                                            val now = Clock.System.now().toEpochMilliseconds()
                                                            onExercisesChange(
                                                                normalizeSupersetTail(exercises + programExerciseFromCatalog(cat, now))
                                                            )
                                                            lastAddedName = cat.name
                                                        },
                                                        primary = !isAdded,
                                                        soft = isAdded
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = t.border, thickness = 1.dp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Nella seduta: ${exercises.size} ${if (exercises.size == 1) "esercizio" else "esercizi"}",
                                        color = t.muted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OmniFitPillButton(
                                        text = "Fatto",
                                        onClick = {
                                            showCatalog = false
                                            lastAddedName = null
                                        },
                                        primary = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Import Single Workout Modal Dialog (isolated scroll)
            if (showImport && singleTemplatesToImport.isNotEmpty()) {
                Dialog(
                    onDismissRequest = { showImport = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(t.cardRadius),
                        color = t.surface,
                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.65f)
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Importa da Scheda Singola", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                IconButton(onClick = { showImport = false }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = t.muted)
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(singleTemplatesToImport, key = { it.id }) { single ->
                                    Surface(
                                        shape = RoundedCornerShape(t.inputRadius),
                                        color = t.surface2,
                                        border = BorderStroke(1.dp, t.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val now = Clock.System.now().toEpochMilliseconds()
                                                val cloned = single.exercises.mapIndexed { idx, ex ->
                                                    ex.copy(id = "imp_${now}_$idx")
                                                }
                                                onExercisesChange(normalizeSupersetTail(exercises + cloned))
                                                showImport = false
                                                onMessage("Importata \"${single.name}\"")
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(single.name, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text("${single.exercises.size} esercizi", color = t.muted, fontSize = 11.sp)
                                            }
                                            Text("Importa", color = t.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Exercise Cards list
            if (exercises.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.surface2,
                    border = BorderStroke(1.dp, t.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ancora nessun esercizio. Aggiungi dal Catalogo oppure passa allo switch Testo Keep qui sopra.",
                        color = t.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    exercises.forEachIndexed { idx, ex ->
                        androidx.compose.runtime.key(ex.id) {
                            val prevLinked = idx > 0 && exercises[idx - 1].supersetWithNext
                            val linked = prevLinked || ex.supersetWithNext

                            var setsText by remember(ex.id) { mutableStateOf(ex.setsCount.toString()) }
                            LaunchedEffect(ex.setsCount) {
                                if (setsText.isNotBlank() && setsText.toIntOrNull() != ex.setsCount) {
                                    setsText = ex.setsCount.toString()
                                }
                            }

                            var restText by remember(ex.id) { mutableStateOf(ex.restSec.toString()) }
                            LaunchedEffect(ex.restSec) {
                                if (restText.isNotBlank() && restText.toIntOrNull() != ex.restSec) {
                                    restText = ex.restSec.toString()
                                }
                            }

                            var effortText by remember(ex.id, effortScale) {
                                mutableStateOf(
                                    ex.rirTarget?.let {
                                        EffortScaleConverter.formatEffortNumber(EffortScaleConverter.toDisplayValue(it, effortScale))
                                    }.orEmpty()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (prevLinked) {
                                    Text(
                                        text = "↳ Superset con il precedente",
                                        color = t.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(start = 10.dp)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    if (linked) {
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
                                            .padding(start = if (linked) 8.dp else 0.dp),
                                        shape = RoundedCornerShape(t.inputRadius),
                                        color = t.surface2,
                                        border = BorderStroke(1.dp, if (linked) t.accent else t.border)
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
                                                Text(
                                                    text = "${idx + 1}. ${ex.name}",
                                                    color = t.text,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            if (idx > 0) {
                                                                val mutable = exercises.toMutableList()
                                                                val tmp = mutable[idx - 1]
                                                                mutable[idx - 1] = mutable[idx]
                                                                mutable[idx] = tmp
                                                                onExercisesChange(normalizeSupersetTail(mutable))
                                                            }
                                                        },
                                                        enabled = idx > 0,
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Su", tint = if (idx > 0) t.text else t.muted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            if (idx < exercises.lastIndex) {
                                                                val mutable = exercises.toMutableList()
                                                                val tmp = mutable[idx + 1]
                                                                mutable[idx + 1] = mutable[idx]
                                                                mutable[idx] = tmp
                                                                onExercisesChange(normalizeSupersetTail(mutable))
                                                            }
                                                        },
                                                        enabled = idx < exercises.lastIndex,
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Giù", tint = if (idx < exercises.lastIndex) t.text else t.muted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            val mutable = exercises.toMutableList().apply { removeAt(idx) }
                                                            onExercisesChange(normalizeSupersetTail(mutable))
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Rimuovi", tint = t.err, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }

                                            // Sets / Reps / Rest / Effort target row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = setsText,
                                                    onValueChange = { raw ->
                                                        val clean = raw.filter { it.isDigit() }.take(2)
                                                        setsText = clean
                                                        clean.toIntOrNull()?.takeIf { it in 1..30 }?.let { parsed ->
                                                            onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(setsCount = parsed) else item })
                                                        }
                                                    },
                                                    label = { Text("Serie", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.weight(0.85f)
                                                )
                                                OutlinedTextField(
                                                    value = ex.repsSpec,
                                                    onValueChange = { raw ->
                                                        val sec = if (ex.isTimed) Regex("^\\d+").find(raw)?.value?.toIntOrNull() else ex.targetSec
                                                        onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(repsSpec = raw, targetSec = sec) else item })
                                                    },
                                                    label = { Text(if (ex.isTimed) "Sec" else "Reps", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.weight(1.1f)
                                                )
                                                OutlinedTextField(
                                                    value = restText,
                                                    onValueChange = { raw ->
                                                        val clean = raw.filter { it.isDigit() }.take(3)
                                                        restText = clean
                                                        clean.toIntOrNull()?.takeIf { it in 1..600 }?.let { parsed ->
                                                            onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(restSec = parsed) else item })
                                                        }
                                                    },
                                                    label = { Text("Rec(s)", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.weight(0.95f)
                                                )
                                                OutlinedTextField(
                                                    value = effortText,
                                                    onValueChange = { raw ->
                                                        val clean = raw.filter { it.isDigit() || it == ',' || it == '.' }.take(4)
                                                        effortText = clean
                                                        if (clean.isBlank()) {
                                                            onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(rirTarget = null) else item })
                                                        } else if (!clean.endsWith(',') && !clean.endsWith('.')) {
                                                            clean.replace(',', '.').toDoubleOrNull()?.let { parsed ->
                                                                val canonical = EffortScaleConverter.fromDisplayValue(parsed, effortScale)
                                                                onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(rirTarget = canonical) else item })
                                                            }
                                                        }
                                                    },
                                                    label = { Text(effortScale.name, fontSize = 10.sp) },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.weight(0.85f)
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = ex.tempo.orEmpty(),
                                                    onValueChange = { raw ->
                                                        onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(tempo = raw.ifBlank { null }) else item })
                                                    },
                                                    label = { Text("Tempo", fontSize = 10.sp) },
                                                    placeholder = { Text("3-1-1-0", fontSize = 11.sp) },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.width(104.dp)
                                                )
                                                OutlinedTextField(
                                                    value = ex.fixedNote,
                                                    onValueChange = { raw ->
                                                        onExercisesChange(exercises.mapIndexed { i, item -> if (i == idx) item.copy(fixedNote = raw) else item })
                                                    },
                                                    label = { Text("Nota fissa", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(t.inputRadius),
                                                    colors = fieldColors,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            if (idx < exercises.lastIndex) {
                                                OmniFitPillButton(
                                                    text = if (ex.supersetWithNext) "Superset attivo con il prossimo" else "Superset con il prossimo",
                                                    onClick = {
                                                        onExercisesChange(exercises.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(supersetWithNext = !item.supersetWithNext) else item
                                                        })
                                                    },
                                                    primary = ex.supersetWithNext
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
    }

    if (showKeepGuide) {
        AlertDialog(
            onDismissRequest = { showKeepGuide = false },
            containerColor = t.surface,
            title = {
                Text(
                    text = "Come scrivere la scheda",
                    color = t.text,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Scrivi un esercizio per riga. OmniFit riconosce automaticamente:",
                        color = t.muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Text(
                        text = "• Serie × ripetizioni: 4x8, 3x8-10, 12/10/8, 3xMAX, 3x45s\n" +
                            "• Sforzo: RIR 2 oppure RPE 8\n" +
                            "• Recupero: rec 90s oppure rec 2'\n" +
                            "• Tempo esecuzione: 3-1-1-0\n" +
                            "• Corpo libero: BW\n" +
                            "• Superset: inizia la riga successiva con + oppure SS:\n" +
                            "• Nota fissa: aggiungi - testo nota alla fine",
                        color = t.text,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Surface(
                        color = t.surface2,
                        shape = RoundedCornerShape(t.inputRadius),
                        border = BorderStroke(1.dp, t.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ESEMPIO",
                                color = t.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "Panca manubri 4x8-10 RIR 2 rec 2' - fermo al petto\n" +
                                    "+ Rematore manubrio 3x10 rec 90s\n" +
                                    "Plank 3x45s rec 60s - bacino neutro",
                                color = t.text,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeepGuide = false }) {
                    Text("Ho capito", color = t.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) t.accent else t.surface,
        border = BorderStroke(1.dp, if (selected) t.accent else t.border)
    ) {
        Text(
            text = label,
            color = if (selected) t.accentFg else t.muted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

fun programExerciseFromCatalog(cat: CatalogExercise, epochMs: Long): ProgramExercise = ProgramExercise(
    id = "${cat.id}_$epochMs",
    catalogId = cat.id,
    name = cat.name,
    setsCount = 3,
    repsSpec = if (cat.isTimed) "45s" else "8-10",
    restSec = if (cat.isTimed) 60 else 90,
    rirTarget = 2.0,
    isBodyweight = cat.isBodyweight || cat.equipment == EquipmentType.CORPO_LIBERO,
    isTimed = cat.isTimed,
    targetSec = if (cat.isTimed) 45 else null,
    isUnilateral = cat.isUnilateral
)
