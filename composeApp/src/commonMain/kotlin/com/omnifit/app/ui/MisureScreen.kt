package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.ui.components.fmtIt
import com.omnifit.app.ui.components.fmtShortDateIt
import com.omnifit.shared.domain.BodyCompositionCalculator
import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.BodyCompositionResult
import com.omnifit.shared.model.BodyMeasurementEntry
import com.omnifit.shared.model.OptionalMeasureType
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile
import kotlinx.datetime.Clock
import kotlin.math.round

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MisureScreen(
    profile: UserProfile,
    preferences: UserPreferences,
    measurements: List<BodyMeasurementEntry>,
    onAddMeasurement: (BodyMeasurementEntry) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onUpdateVisibleOptional: (List<OptionalMeasureType>) -> Unit,
    onOpenProfile: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    var showNewDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    val latest = measurements.firstOrNull()
    val prev = measurements.getOrNull(1)
    val isFemale = profile.sex == BiologicalSex.FEMALE
    val sexLabel = if (isFemale) "Donna" else "Uomo"

    val navyResult = remember(profile.heightCm, profile.sex, latest) {
        if (latest == null) null
        else BodyCompositionCalculator.calculateUsNavy(profile.heightCm, profile.sex, latest)
    }

    // Filter out measures already shown as base in the top card for the user's biological sex
    val availableOptionalPool = remember(isFemale) {
        if (isFemale) {
            OptionalMeasureType.entries.filter { it != OptionalMeasureType.WAIST_CM && it != OptionalMeasureType.HIPS_CM }
        } else {
            OptionalMeasureType.entries
        }
    }
    val visibleOptionals = availableOptionalPool.filter { it in preferences.visibleOptionalMeasures }

    fun delta(cur: Double?, old: Double?): Double? {
        if (cur == null || old == null) return null
        val d = round((cur - old) * 10.0) / 10.0
        return if (d == 0.0) null else d
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Misure", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = (latest?.let { "Ultima: ${fmtShortDateIt(it.recordedAtEpochMs)} · " } ?: "") +
                        "$sexLabel · ${profile.heightCm?.let { "${it.toInt()} cm" } ?: "Altezza mancante"}",
                    color = t.muted,
                    fontSize = 12.sp
                )
            }
            OmniFitPillButton(
                text = "+ Rilevazione",
                onClick = { showNewDialog = true },
                primary = true
            )
        }

        // Top Unified Body Composition Card (U.S. Navy read-only + driving base measures)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(t.cardRadius),
            color = t.surface,
            border = BorderStroke(1.5.dp, t.accent)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (t.isSport) "COMPOSIZIONE CORPOREA" else "Composizione Corporea",
                        color = t.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (t.isSport) 0.9.sp else 0.2.sp
                    )
                    Surface(color = t.surface2, shape = RoundedCornerShape(999.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = t.muted, modifier = Modifier.size(11.dp))
                            Text("Calcolata · Sola lettura", color = t.muted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                when (navyResult) {
                    is BodyCompositionResult.Success -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text("Massa Grassa (U.S. Navy)", color = t.muted, fontSize = 12.sp)
                                Text(
                                    text = "${fmtIt(navyResult.bodyFatPercent, 1)}%",
                                    color = t.text,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (navyResult.leanMassKg != null && navyResult.fatMassKg != null) {
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${fmtIt(navyResult.leanMassKg!!, 1)} kg magra", color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("${fmtIt(navyResult.fatMassKg!!, 1)} kg grassa", color = t.muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    is BodyCompositionResult.Incomplete -> {
                        Text(
                            text = "Inserisci ${navyResult.missingFields.joinToString(" e ")} per calcolare la Massa Grassa.",
                            color = t.warn,
                            fontSize = 12.sp
                        )
                        if ("Altezza (Profilo)" in navyResult.missingFields) {
                            OmniFitPillButton(text = "Imposta altezza nel Profilo", onClick = onOpenProfile, soft = true, primary = false)
                        }
                    }

                    is BodyCompositionResult.Invalid -> {
                        Text(navyResult.message, color = t.warn, fontSize = 12.sp)
                    }

                    null -> {
                        Text(
                            text = "Premi \"+ Rilevazione\" per registrare peso e circonferenze base e calcolare Massa Grassa % e Massa Magra.",
                            color = t.muted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Base measures grid inside top unified card
                val baseTiles = if (isFemale) {
                    listOf(
                        Triple("Peso", latest?.weightKg, "kg" to delta(latest?.weightKg, prev?.weightKg)),
                        Triple("Collo", latest?.neckCm, "cm" to delta(latest?.neckCm, prev?.neckCm)),
                        Triple("Vita", latest?.waistCm, "cm" to delta(latest?.waistCm, prev?.waistCm)),
                        Triple("Fianchi", latest?.hipsCm, "cm" to delta(latest?.hipsCm, prev?.hipsCm))
                    )
                } else {
                    listOf(
                        Triple("Peso", latest?.weightKg, "kg" to delta(latest?.weightKg, prev?.weightKg)),
                        Triple("Collo", latest?.neckCm, "cm" to delta(latest?.neckCm, prev?.neckCm)),
                        Triple("Addome", latest?.abdomenCm, "cm" to delta(latest?.abdomenCm, prev?.abdomenCm))
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    baseTiles.forEach { (label, value, unitAndDelta) ->
                        val (unit, d) = unitAndDelta
                        Surface(
                            shape = RoundedCornerShape(t.inputRadius),
                            color = t.surface2,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(label, color = t.muted, fontSize = 10.sp)
                                Text(
                                    text = value?.let { "${fmtIt(it, 1)} $unit" } ?: "—",
                                    color = t.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = d?.let { "${if (it > 0) "+" else ""}${fmtIt(it, 1)}" } ?: "base",
                                    color = if (d != null) t.accent else t.muted,
                                    fontSize = 10.sp,
                                    fontWeight = if (d != null) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bilateral symmetry chips
        val symBadges = remember(latest, preferences.visibleOptionalMeasures) {
            buildList {
                val map = latest?.optionalValues.orEmpty()
                fun pair(r: OptionalMeasureType, l: OptionalMeasureType, title: String) {
                    if (r in preferences.visibleOptionalMeasures && l in preferences.visibleOptionalMeasures) {
                        val rv = map[r]; val lv = map[l]
                        if (rv != null && lv != null) {
                            val d = round((rv - lv) * 10.0) / 10.0
                            add("$title Dx vs Sx: ${if (d > 0) "+" else ""}${fmtIt(d, 1)} cm")
                        }
                    }
                }
                pair(OptionalMeasureType.THIGH_RIGHT_CM, OptionalMeasureType.THIGH_LEFT_CM, "Coscia")
                pair(OptionalMeasureType.ARM_RIGHT_CM, OptionalMeasureType.ARM_LEFT_CM, "Braccio")
                pair(OptionalMeasureType.CALF_RIGHT_CM, OptionalMeasureType.CALF_LEFT_CM, "Polpaccio")
                pair(OptionalMeasureType.ANKLE_DORSIFLEXION_RIGHT_CM, OptionalMeasureType.ANKLE_DORSIFLEXION_LEFT_CM, "Caviglia")
            }
        }

        // Optional Measures Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OmniFitSectionLabel("Altre Misure (Opzionali)")
            OmniFitPillButton(text = "Personalizza misure", onClick = { showFilterDialog = true }, primary = false)
        }

        if (symBadges.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                symBadges.forEach { b ->
                    Surface(
                        color = t.surface2,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, t.border)
                    ) {
                        Text(b, color = t.text, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }

        if (visibleOptionals.isEmpty()) {
            OmniFitCard(tonal = true) {
                Text("Nessuna misura opzionale attiva. Usa \"Personalizza misure\" per aggiungerne.", color = t.muted, fontSize = 12.sp)
            }
        } else {
            visibleOptionals.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { type ->
                        val v = latest?.optionalValues?.get(type)
                        val oldV = prev?.optionalValues?.get(type)
                        val d = delta(v, oldV)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(t.cardRadius),
                            color = t.surface,
                            border = BorderStroke(1.dp, t.border)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(type.label, color = t.muted, fontSize = 11.sp, maxLines = 1)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = v?.let { "${fmtIt(it, 1)} ${type.unit}" } ?: "—",
                                        color = t.text,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (d != null) {
                                        Text(
                                            text = "${if (d > 0) "+" else ""}${fmtIt(d, 1)}",
                                            color = t.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Column(modifier = Modifier.weight(1f)) {}
                    }
                }
            }
        }

        // Expandable Measurement History
        if (measurements.isNotEmpty()) {
            OmniFitCard(tonal = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showHistory = !showHistory },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OmniFitSectionLabel("Storico rilevazioni (${measurements.size})")
                    Text(if (showHistory) "Chiudi" else "Mostra", color = t.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (showHistory) {
                    measurements.forEach { entry ->
                        val res = BodyCompositionCalculator.calculateUsNavy(profile.heightCm, profile.sex, entry)
                        val bfTxt = if (res is BodyCompositionResult.Success) " · ${fmtIt(res.bodyFatPercent, 1)}% BF" else ""
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmtShortDateIt(entry.recordedAtEpochMs), color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = (entry.weightKg?.let { "${fmtIt(it, 1)} kg" } ?: "Peso —") + bfTxt,
                                    color = t.muted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { onDeleteMeasurement(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = t.err, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Filter Optional Measures Dialog
    if (showFilterDialog) {
        var draftSet by remember { mutableStateOf(preferences.visibleOptionalMeasures.toSet()) }
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = t.surface,
            title = { Text("Personalizza misure", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Le misure base U.S. Navy restano sempre visibili nella card in alto. Nascondere una misura non cancella lo storico.",
                        color = t.muted,
                        fontSize = 11.sp
                    )
                    availableOptionalPool.forEach { opt ->
                        val checked = opt in draftSet
                        Surface(
                            shape = RoundedCornerShape(t.inputRadius),
                            color = t.surface2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftSet = if (checked) draftSet - opt else draftSet + opt
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(opt.label, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { draftSet = if (it) draftSet + opt else draftSet - opt },
                                    colors = CheckboxDefaults.colors(checkedColor = t.accent, checkmarkColor = t.accentFg)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OmniFitPillButton(
                    text = "Salva vista",
                    onClick = {
                        onUpdateVisibleOptional(draftSet.toList())
                        showFilterDialog = false
                    },
                    primary = true
                )
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Annulla", color = t.muted) }
            }
        )
    }

    // New Measurement Dialog with Live U.S. Navy Preview
    if (showNewDialog) {
        var weightTxt by remember { mutableStateOf(latest?.weightKg?.let { fmtIt(it, 1) }.orEmpty()) }
        var neckTxt by remember { mutableStateOf(latest?.neckCm?.let { fmtIt(it, 1) }.orEmpty()) }
        var abdomenTxt by remember { mutableStateOf(latest?.abdomenCm?.let { fmtIt(it, 1) }.orEmpty()) }
        var waistTxt by remember { mutableStateOf(latest?.waistCm?.let { fmtIt(it, 1) }.orEmpty()) }
        var hipsTxt by remember { mutableStateOf(latest?.hipsCm?.let { fmtIt(it, 1) }.orEmpty()) }
        val optTexts = remember {
            mutableStateMapOf<OptionalMeasureType, String>().apply {
                visibleOptionals.forEach { opt ->
                    this[opt] = latest?.optionalValues?.get(opt)?.let { fmtIt(it, 1) }.orEmpty()
                }
            }
        }

        fun parseOpt(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

        val previewEntry = BodyMeasurementEntry(
            id = "preview",
            recordedAtEpochMs = 0L,
            weightKg = parseOpt(weightTxt),
            neckCm = parseOpt(neckTxt),
            abdomenCm = parseOpt(abdomenTxt),
            waistCm = parseOpt(waistTxt),
            hipsCm = parseOpt(hipsTxt)
        )
        val previewRes = BodyCompositionCalculator.calculateUsNavy(profile.heightCm, profile.sex, previewEntry)

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = t.accent,
            unfocusedBorderColor = t.border,
            focusedTextColor = t.text,
            unfocusedTextColor = t.text,
            focusedContainerColor = t.surface2,
            unfocusedContainerColor = t.surface2
        )

        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            containerColor = t.surface,
            title = { Text("Nuova rilevazione", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(color = t.accentSoft, shape = RoundedCornerShape(t.inputRadius), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            when (previewRes) {
                                is BodyCompositionResult.Success -> {
                                    Text("Anteprima live · U.S. Navy (sola lettura)", color = t.accentSoftFg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${fmtIt(previewRes.bodyFatPercent, 1)}%" +
                                            if (previewRes.leanMassKg != null) " · ${fmtIt(previewRes.leanMassKg!!, 1)} kg magra · ${fmtIt(previewRes.fatMassKg!!, 1)} kg grassa" else "",
                                        color = t.accentSoftFg,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                is BodyCompositionResult.Incomplete -> {
                                    Text("Manca ${previewRes.missingFields.joinToString(" e ")}", color = t.accentSoftFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                is BodyCompositionResult.Invalid -> {
                                    Text(previewRes.message, color = t.accentSoftFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    OmniFitSectionLabel("Misure Base")
                    MeasureField("Peso (kg)", weightTxt, { weightTxt = it }, fieldColors)
                    MeasureField("Collo (cm)", neckTxt, { neckTxt = it }, fieldColors)
                    if (isFemale) {
                        MeasureField("Vita (cm)", waistTxt, { waistTxt = it }, fieldColors)
                        MeasureField("Fianchi (cm)", hipsTxt, { hipsTxt = it }, fieldColors)
                    } else {
                        MeasureField("Addome (cm)", abdomenTxt, { abdomenTxt = it }, fieldColors)
                    }

                    if (visibleOptionals.isNotEmpty()) {
                        OmniFitSectionLabel("Altre Misure attive")
                        visibleOptionals.forEach { opt ->
                            MeasureField(
                                label = "${opt.label} (${opt.unit})",
                                value = optTexts[opt].orEmpty(),
                                onValueChange = { optTexts[opt] = it },
                                colors = fieldColors
                            )
                        }
                    }
                }
            },
            confirmButton = {
                OmniFitPillButton(
                    text = "Salva",
                    onClick = {
                        val now = Clock.System.now().toEpochMilliseconds()
                        val optionalMap = buildMap<OptionalMeasureType, Double> {
                            visibleOptionals.forEach { opt ->
                                parseOpt(optTexts[opt].orEmpty())?.let { put(opt, it) }
                            }
                        }
                        onAddMeasurement(
                            BodyMeasurementEntry(
                                id = "meas_$now",
                                recordedAtEpochMs = now,
                                weightKg = parseOpt(weightTxt),
                                neckCm = parseOpt(neckTxt),
                                abdomenCm = parseOpt(abdomenTxt),
                                waistCm = parseOpt(waistTxt),
                                hipsCm = parseOpt(hipsTxt),
                                optionalValues = optionalMap
                            )
                        )
                        showNewDialog = false
                    },
                    primary = true
                )
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Annulla", color = t.muted) }
            }
        )
    }
}

@Composable
private fun MeasureField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    colors: androidx.compose.material3.TextFieldColors
) {
    val t = LocalOmniFitTokens.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(t.inputRadius),
        colors = colors,
        modifier = Modifier.fillMaxWidth()
    )
}
