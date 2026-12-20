package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.ui.components.fmtIt
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.ExerciseHistoryResolver
import com.omnifit.shared.domain.OneRmProgressPoint
import com.omnifit.shared.model.CatalogExercise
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
    val expandedCalc = remember { mutableStateMapOf<String, Boolean>() }

    val weightedCatalog = remember(catalog) {
        catalog.filter { !it.isBodyweight && !it.isTimed }
    }
    val trackedExercises = remember(weightedCatalog, preferences.tracked1RmExerciseIds) {
        weightedCatalog.filter { it.id in preferences.tracked1RmExerciseIds }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Progressi", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "Solo 1RM stimato (Epley + ${preferences.effortScale.name}) · Esercizi scelti da te",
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
            trackedExercises.forEach { cat ->
                val points = remember(cat.id, logs) {
                    ExerciseHistoryResolver.oneRmSeriesForExercise(cat.id, logs)
                }
                val isCalcOpen = expandedCalc[cat.id] ?: false

                OmniFitCard {
                    if (points.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cat.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Surface(color = t.surface2, shape = RoundedCornerShape(999.dp)) {
                                Text(cat.muscleGroup.label, color = t.muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text(
                            text = "Completa una seduta con questo esercizio per calcolare il primo 1RM stimato.",
                            color = t.muted,
                            fontSize = 12.sp
                        )
                    } else {
                        val best = points.maxBy { it.estimate.roundedKg }
                        val first = points.first()
                        val delta = best.estimate.roundedKg - first.estimate.roundedKg
                        val effortDisplay = EffortScaleConverter.formatEffortNumber(
                            EffortScaleConverter.toDisplayValue(best.estimate.effectiveRir, preferences.effortScale)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "da ${fmtIt(best.estimate.weightKg, 2)} kg × ${best.estimate.reps} @ ${preferences.effortScale.name} $effortDisplay",
                                    color = t.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${fmtIt(best.estimate.roundedKg, 1)} kg",
                                    color = t.text,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (delta != 0.0) {
                                    Text(
                                        text = "${if (delta > 0) "+" else ""}${fmtIt(delta, 1)} kg",
                                        color = if (delta > 0) t.ok else t.err,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (points.size >= 2) {
                            OneRmLineChart(
                                points = points,
                                accentColor = t.accent,
                                surfaceColor = t.surface,
                                gridColor = t.border,
                                textColor = t.text,
                                mutedColor = t.muted
                            )
                        } else {
                            Surface(color = t.surface2, shape = RoundedCornerShape(t.inputRadius), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "1 rilevazione salvata (${points.first().label}): aggiungi almeno un'altra seduta per il grafico trend.",
                                    color = t.muted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isCalcOpen) "Nascondi dettaglio calcolo" else "Dettaglio calcolo",
                            color = t.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { expandedCalc[cat.id] = !isCalcOpen }
                        )

                        if (isCalcOpen) {
                            Surface(
                                color = t.surface2,
                                shape = RoundedCornerShape(t.inputRadius),
                                border = BorderStroke(1.dp, t.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("Formula Epley adattata con RIR", color = t.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${fmtIt(best.estimate.weightKg, 2)} × (1 + (${best.estimate.reps} + ${fmtIt(best.estimate.effectiveRir, 1)}) / 30) = ${fmtIt(best.estimate.rawKg, 2)} → ${fmtIt(best.estimate.roundedKg, 1)} kg",
                                        color = t.muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        var search by remember { mutableStateOf("") }
        var draftSelection by remember { mutableStateOf(preferences.tracked1RmExerciseIds.toSet()) }
        val filtered = weightedCatalog.filter {
            search.isBlank() || it.name.lowercase().contains(search.trim().lowercase())
        }

        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = t.surface,
            title = { Text("Scegli esercizi da monitorare", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Cerca esercizio...", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(t.inputRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = t.accent,
                            unfocusedBorderColor = t.border,
                            focusedTextColor = t.text,
                            unfocusedTextColor = t.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .heightIn(max = 280.dp)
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
                                        Text("${cat.muscleGroup.label} · ${cat.equipment.label}", color = t.muted, fontSize = 10.sp)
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
private fun OneRmLineChart(
    points: List<OneRmProgressPoint>,
    accentColor: Color,
    surfaceColor: Color,
    gridColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val values = points.map { it.estimate.roundedKg }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.takeLast(6).forEach { pt ->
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
                .height(90.dp)
                .padding(horizontal = 8.dp)
        ) {
            val drawPoints = points.takeLast(6)
            val drawVals = drawPoints.map { it.estimate.roundedKg }
            val padY = 12.dp.toPx()
            val usableH = (size.height - padY * 2).coerceAtLeast(10f)
            val stepX = if (drawVals.size > 1) size.width / (drawVals.size - 1) else 0f

            // Subtle baseline
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height - padY),
                end = Offset(size.width, size.height - padY),
                strokeWidth = 1.dp.toPx()
            )

            val coords = drawVals.mapIndexed { idx, v ->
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
                drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = surfaceColor, radius = 2.dp.toPx(), center = pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.takeLast(6).forEach { pt ->
                Text(text = pt.label, color = mutedColor, fontSize = 10.sp)
            }
        }
    }
}
