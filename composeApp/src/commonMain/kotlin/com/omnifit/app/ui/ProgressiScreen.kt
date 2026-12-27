package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.ui.components.CatalogFilterBar
import com.omnifit.app.ui.components.fmtIt
import com.omnifit.shared.domain.CatalogMatcher
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.ExerciseHistoryResolver
import com.omnifit.shared.domain.OneRmProgressPoint
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.WorkoutSessionLog

@Composable
fun ProgressiScreen(
    catalog: List<CatalogExercise>,
    logs: List<WorkoutSessionLog>,
    preferences: UserPreferences,
    onUpdateTrackedIds: (List<String>) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var showPicker by remember { mutableStateOf(false) }
    var popupExercise by remember { mutableStateOf<CatalogExercise?>(null) }

    val weightedCatalog = remember(catalog) {
        catalog.filter { !it.isBodyweight && !it.isTimed }
    }
    val trackedExercises = remember(weightedCatalog, preferences.tracked1RmExerciseIds) {
        weightedCatalog.filter { it.id in preferences.tracked1RmExerciseIds }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Progressi", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "1RM stimato (Epley + ${preferences.effortScale.name}) · Tocca una card per il grafico",
                    color = t.muted,
                    fontSize = 12.sp
                )
            }
            OmniFitPillButton(
                text = "Scegli esercizi",
                onClick = { showPicker = true },
                primary = false,
                soft = true
            )
        }

        if (trackedExercises.isEmpty()) {
            OmniFitCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Nessun esercizio selezionato", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Premi \"Scegli esercizi\" per monitorare solo l'1RM stimato degli esercizi che vuoi tu.",
                        color = t.muted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Compact 1-row clickable cards: 5-7 exercises fit cleanly on screen
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                trackedExercises.forEach { cat ->
                    val points = remember(cat.id, logs) {
                        ExerciseHistoryResolver.oneRmSeriesForExercise(cat.id, logs)
                    }
                    CompactOneRmRowCard(
                        exercise = cat,
                        points = points,
                        effortScale = preferences.effortScale,
                        onClick = { popupExercise = cat }
                    )
                }
            }
        }
    }

    // Pop-up modal Dialog with full trend chart, KPI strip, Epley breakdown & recent sessions
    popupExercise?.let { cat ->
        val points = remember(cat.id, logs) {
            ExerciseHistoryResolver.oneRmSeriesForExercise(cat.id, logs)
        }
        OneRmDetailPopupDialog(
            exercise = cat,
            points = points,
            effortScale = preferences.effortScale,
            onDismiss = { popupExercise = null }
        )
    }

    if (showPicker) {
        var search by remember { mutableStateOf("") }
        var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
        var selectedSubGroup by remember { mutableStateOf<MuscleSubGroup?>(null) }
        var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }
        var draftSelection by remember { mutableStateOf(preferences.tracked1RmExerciseIds.toSet()) }
        val filtered = remember(weightedCatalog, search, selectedMuscle, selectedSubGroup, selectedEquipment) {
            CatalogMatcher.filterCatalog(
                catalog = weightedCatalog,
                query = search,
                muscleGroup = selectedMuscle,
                subGroup = selectedSubGroup,
                equipment = selectedEquipment
            )
        }

        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = t.surface,
            title = { Text("Scegli esercizi da monitorare", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CatalogFilterBar(
                        searchQuery = search,
                        onSearchQueryChange = { search = it },
                        selectedMuscle = selectedMuscle,
                        onSelectMuscle = { selectedMuscle = it },
                        selectedSubGroup = selectedSubGroup,
                        onSelectSubGroup = { selectedSubGroup = it },
                        selectedEquipment = selectedEquipment,
                        onSelectEquipment = { selectedEquipment = it },
                        resultCount = filtered.size
                    )
                    Column(
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filtered.forEach { cat ->
                            val checked = cat.id in draftSelection
                            Surface(
                                shape = RoundedCornerShape(t.inputRadius),
                                color = t.surface2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draftSelection = if (checked) draftSelection - cat.id else draftSelection + cat.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${cat.groupSummaryLabel()} · ${cat.equipment.label}", color = t.muted, fontSize = 10.sp)
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            draftSelection = if (it) draftSelection + cat.id else draftSelection - cat.id
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = t.accent, checkmarkColor = t.accentFg)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OmniFitPillButton(
                    text = "Salva (${draftSelection.size})",
                    onClick = {
                        onUpdateTrackedIds(draftSelection.toList())
                        showPicker = false
                    },
                    primary = true
                )
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Annulla", color = t.muted)
                }
            }
        )
    }
}

@Composable
private fun CompactOneRmRowCard(
    exercise: CatalogExercise,
    points: List<OneRmProgressPoint>,
    effortScale: EffortScale,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val best = points.maxByOrNull { it.estimate.roundedKg }
    val first = points.firstOrNull()
    val delta = if (best != null && first != null) best.estimate.roundedKg - first.estimate.roundedKg else 0.0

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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = exercise.name,
                    color = t.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (best != null) {
                    val effortDisplay = EffortScaleConverter.formatEffortNumber(
                        EffortScaleConverter.toDisplayValue(best.estimate.effectiveRir, effortScale)
                    )
                    Text(
                        text = "${fmtIt(best.estimate.weightKg, 2)} kg × ${best.estimate.reps} @ ${effortScale.name} $effortDisplay",
                        color = t.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "${exercise.muscleGroup.label} · Completa una seduta per la stima",
                        color = t.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (best != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${fmtIt(best.estimate.roundedKg, 1)} kg",
                            color = t.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (delta != 0.0) {
                            Text(
                                text = "${if (delta > 0) "+" else ""}${fmtIt(delta, 1)} kg",
                                color = if (delta > 0) t.ok else t.err,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(t.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                            contentDescription = "Apri grafico",
                            tint = t.accentSoftFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Surface(color = t.surface2, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = exercise.muscleGroup.label,
                        color = t.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OneRmDetailPopupDialog(
    exercise: CatalogExercise,
    points: List<OneRmProgressPoint>,
    effortScale: EffortScale,
    onDismiss: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val best = points.maxByOrNull { it.estimate.roundedKg }
    val latest = points.lastOrNull()
    val first = points.firstOrNull()
    val delta = if (latest != null && first != null) latest.estimate.roundedKg - first.estimate.roundedKg else 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(t.cardRadius),
            color = t.surface,
            border = BorderStroke(1.dp, t.border),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise.name,
                            color = t.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${exercise.muscleGroup.label} · ${exercise.equipment.label}",
                            color = t.muted,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = t.muted)
                    }
                }

                HorizontalDivider(color = t.border, thickness = 1.dp)

                if (best == null || latest == null) {
                    Surface(
                        color = t.surface2,
                        shape = RoundedCornerShape(t.inputRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nessuna serie completata per questo esercizio. Completa almeno una seduta con carico e ripetizioni per stimare il tuo 1RM.",
                            color = t.muted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    // KPI Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PopupKpiTile(
                            label = "Miglior 1RM",
                            value = "${fmtIt(best.estimate.roundedKg, 1)} kg",
                            valueColor = t.accent,
                            modifier = Modifier.weight(1f)
                        )
                        PopupKpiTile(
                            label = "Ultimo",
                            value = "${fmtIt(latest.estimate.roundedKg, 1)} kg",
                            valueColor = t.text,
                            modifier = Modifier.weight(1f)
                        )
                        PopupKpiTile(
                            label = "Variazione",
                            value = if (delta == 0.0) "0,0 kg" else "${if (delta > 0) "+" else ""}${fmtIt(delta, 1)} kg",
                            valueColor = when {
                                delta > 0 -> t.ok
                                delta < 0 -> t.err
                                else -> t.muted
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Trend Chart
                    if (points.size >= 2) {
                        Surface(
                            color = t.surface2,
                            shape = RoundedCornerShape(t.inputRadius),
                            border = BorderStroke(1.dp, t.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OmniFitSectionLabel("Andamento 1RM (ultime ${points.takeLast(6).size} sedute)")
                                OneRmLineChart(
                                    points = points,
                                    accentColor = t.accent,
                                    surfaceColor = t.surface2,
                                    gridColor = t.border,
                                    textColor = t.text,
                                    mutedColor = t.muted
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = t.surface2,
                            shape = RoundedCornerShape(t.inputRadius),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "1 rilevazione salvata (${points.first().label}): registra almeno un'altra seduta per vedere il grafico del trend.",
                                color = t.muted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Formula Breakdown
                    val bestEffortDisplay = EffortScaleConverter.formatEffortNumber(
                        EffortScaleConverter.toDisplayValue(best.estimate.effectiveRir, effortScale)
                    )
                    Surface(
                        color = t.surface2,
                        shape = RoundedCornerShape(t.inputRadius),
                        border = BorderStroke(1.dp, t.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Calcolo 1RM · Formula Epley adattata con ${effortScale.name}",
                                color = t.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Serie migliore: ${fmtIt(best.estimate.weightKg, 2)} kg × ${best.estimate.reps} @ ${effortScale.name} $bestEffortDisplay",
                                color = t.muted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${fmtIt(best.estimate.weightKg, 2)} × (1 + (${best.estimate.reps} + ${fmtIt(best.estimate.effectiveRir, 1)}) / 30) = ${fmtIt(best.estimate.rawKg, 2)} → ${fmtIt(best.estimate.roundedKg, 1)} kg",
                                color = t.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Recent Sessions History (latest 5)
                    OmniFitSectionLabel("Ultime stime")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        points.takeLast(5).reversed().forEach { pt ->
                            val eff = EffortScaleConverter.formatEffortNumber(
                                EffortScaleConverter.toDisplayValue(pt.estimate.effectiveRir, effortScale)
                            )
                            Surface(
                                color = t.surface2,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pt.label, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${fmtIt(pt.estimate.weightKg, 2)} kg × ${pt.estimate.reps} @ ${effortScale.name} $eff",
                                            color = t.muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = "${fmtIt(pt.estimate.roundedKg, 1)} kg",
                                        color = t.text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                OmniFitPillButton(
                    text = "Chiudi",
                    onClick = onDismiss,
                    primary = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PopupKpiTile(
    label: String,
    value: String,
    valueColor: Color,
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = t.muted, fontSize = 10.sp, maxLines = 1)
            Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun OneRmLineChart(
    points: List<OneRmProgressPoint>,
    accentColor: Color,
    surfaceColor: Color,
    gridColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val drawPoints = points.takeLast(6)
    val values = drawPoints.map { it.estimate.roundedKg }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            drawPoints.forEach { pt ->
                Text(
                    text = fmtIt(pt.estimate.roundedKg, 1),
                    color = textColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp)
        ) {
            val padY = 14.dp.toPx()
            val usableH = (size.height - padY * 2).coerceAtLeast(10f)
            val stepX = if (values.size > 1) size.width / (values.size - 1) else 0f

            // Subtle baseline & midpoint line
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height - padY),
                end = Offset(size.width, size.height - padY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, padY + usableH / 2f),
                end = Offset(size.width, padY + usableH / 2f),
                strokeWidth = 1.dp.toPx()
            )

            val coords = values.mapIndexed { idx, v ->
                val x = idx * stepX
                val y = padY + (1f - ((v - minVal) / span).toFloat()) * usableH
                Offset(x, y)
            }

            val path = Path().apply {
                coords.forEachIndexed { idx, offset ->
                    if (idx == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                }
            }
            drawPath(
                path = path,
                color = accentColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            coords.forEach { pt ->
                drawCircle(color = accentColor, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = surfaceColor, radius = 2.2.dp.toPx(), center = pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            drawPoints.forEach { pt ->
                Text(text = pt.label, color = mutedColor, fontSize = 10.sp)
            }
        }
    }
}
