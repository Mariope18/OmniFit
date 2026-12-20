package com.omnifit.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.model.EffortScale
import kotlin.math.round

enum class KeypadField {
    KG,
    REPS,
    SECONDS,
    EFFORT
}

@Composable
fun QuickKeypadDialog(
    exerciseName: String,
    setNumber: Int,
    field: KeypadField,
    effortScale: EffortScale,
    initialValue: Double?,
    fallbackPlaceholder: Double?,
    defaultValue: Double,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onApply: (Double) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val maxDecimals = when (field) {
        KeypadField.KG -> 2
        KeypadField.EFFORT -> 1
        KeypadField.REPS, KeypadField.SECONDS -> 0
    }

    fun clamp(raw: Double): Double {
        val nonNeg = raw.coerceAtLeast(0.0)
        return when (field) {
            KeypadField.KG -> round(nonNeg * 100.0) / 100.0
            KeypadField.REPS, KeypadField.SECONDS -> round(nonNeg)
            KeypadField.EFFORT -> (round(nonNeg * 10.0) / 10.0).coerceIn(0.0, 10.0)
        }
    }

    val startDisplay = remember {
        val canonicalOrInit = initialValue ?: fallbackPlaceholder ?: defaultValue
        val display = if (field == KeypadField.EFFORT) {
            EffortScaleConverter.toDisplayValue(canonicalOrInit, effortScale)
        } else {
            canonicalOrInit
        }
        clamp(display)
    }

    var currentValue by remember { mutableStateOf(startDisplay) }
    var textValue by remember { mutableStateOf(fmtIt(startDisplay, maxDecimals)) }

    fun setNumeric(next: Double) {
        val clamped = clamp(next)
        currentValue = clamped
        textValue = fmtIt(clamped, maxDecimals)
    }

    fun commit() {
        val parsed = textValue.trim().replace(',', '.').toDoubleOrNull()
        val finalDisplay = clamp(parsed ?: currentValue)
        val resultToReturn = if (field == KeypadField.EFFORT) {
            EffortScaleConverter.fromDisplayValue(finalDisplay, effortScale)
        } else {
            finalDisplay
        }
        onApply(resultToReturn)
    }

    val title = when (field) {
        KeypadField.KG -> "Carico (kg)"
        KeypadField.REPS -> "Ripetizioni"
        KeypadField.SECONDS -> "Durata (secondi)"
        KeypadField.EFFORT -> if (effortScale == EffortScale.RPE) "RPE (Sforzo percepito)" else "RIR (Ripetizioni in riserva)"
    }
    val unitSuffix = when (field) {
        KeypadField.KG -> "kg"
        KeypadField.REPS -> "reps"
        KeypadField.SECONDS -> "sec"
        KeypadField.EFFORT -> effortScale.name
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(t.cardRadius),
            color = t.surface,
            border = BorderStroke(1.dp, t.border)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$exerciseName · Serie $setNumber",
                            color = t.muted,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        Text(
                            text = title,
                            color = t.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Chiudi", tint = t.muted)
                    }
                }

                // Direct typing input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { raw ->
                            textValue = raw
                            raw.trim().replace(',', '.').toDoubleOrNull()?.let { parsed ->
                                currentValue = clamp(parsed)
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = t.text,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (field == KeypadField.KG || field == KeypadField.EFFORT) {
                                KeyboardType.Decimal
                            } else {
                                KeyboardType.Number
                            },
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { commit() }),
                        shape = RoundedCornerShape(t.inputRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = t.accent,
                            unfocusedBorderColor = t.border,
                            focusedContainerColor = t.surface2,
                            unfocusedContainerColor = t.surface2,
                            cursorColor = t.accent
                        ),
                        modifier = Modifier.widthIn(min = 140.dp, max = 180.dp)
                    )
                    Text(
                        text = unitSuffix,
                        color = t.muted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }

                // Exact preset buttons mandated by Mario
                when (field) {
                    KeypadField.EFFORT -> {
                        val presets = EffortScaleConverter.quickPresets(effortScale)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { presetVal ->
                                val isSelected = currentValue == presetVal
                                PadButton(
                                    label = EffortScaleConverter.formatEffortNumber(presetVal),
                                    selected = isSelected,
                                    onClick = { setNumeric(presetVal) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    KeypadField.KG -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(-2.5, -1.25, -1.0, -0.5).forEach { delta ->
                                    PadButton(
                                        label = fmtIt(delta, 2),
                                        selected = false,
                                        onClick = { setNumeric(currentValue + delta) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0.5, 1.0, 1.25, 2.5).forEach { delta ->
                                    PadButton(
                                        label = "+${fmtIt(delta, 2)}",
                                        selected = false,
                                        onClick = { setNumeric(currentValue + delta) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    KeypadField.SECONDS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-5.0, -1.0, 1.0, 5.0).forEach { delta ->
                                val sign = if (delta > 0) "+" else ""
                                PadButton(
                                    label = "$sign${delta.toInt()}s",
                                    selected = false,
                                    onClick = { setNumeric(currentValue + delta) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    KeypadField.REPS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-5.0, -1.0, 1.0, 5.0).forEach { delta ->
                                val sign = if (delta > 0) "+" else ""
                                PadButton(
                                    label = "$sign${delta.toInt()}",
                                    selected = false,
                                    onClick = { setNumeric(currentValue + delta) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Clear & Apply
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OmniFitPillButton(
                        text = "Svuota",
                        onClick = onClear,
                        primary = false,
                        modifier = Modifier.widthIn(min = 96.dp)
                    )
                    OmniFitPillButton(
                        text = "Applica",
                        onClick = ::commit,
                        primary = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PadButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(t.buttonRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.buttonRadius),
        color = if (selected) t.accent else t.surface2,
        border = BorderStroke(1.dp, if (selected) t.accent else t.border)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) t.accentFg else t.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
