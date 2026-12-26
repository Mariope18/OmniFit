package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.model.UserPreferences

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    logsCount: Int,
    onBack: () -> Unit,
    onUpdatePreferences: (UserPreferences) -> Unit,
    onExportBackup: (onReady: (String) -> Unit) -> Unit,
    onImportBackup: (String, onDone: (Result<String>) -> Unit) -> Unit,
    onClearWorkoutLogs: () -> Unit,
    onClearAllData: () -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    val clipboard = LocalClipboardManager.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showConfirmClearLogs by remember { mutableStateOf(false) }
    var showConfirmClearAll by remember { mutableStateOf(false) }

    val isSportTheme = preferences.themeMode == ThemeMode.DARK_SPORT
    val presetsPreview = EffortScaleConverter.quickPresets(preferences.effortScale)
        .joinToString(" / ") { EffortScaleConverter.formatEffortNumber(it) }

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
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Indietro",
                    tint = t.text
                )
            }
            Text(
                text = "Impostazioni",
                color = t.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Card (ONLY Dark Sportivo & Material 3 Expressive Light/Dark)
            OmniFitCard {
                OmniFitSectionLabel("Aspetto & Tema")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeOptionCard(
                        title = "Dark Sportivo",
                        subtitle = "Nero + lime",
                        selected = isSportTheme,
                        onClick = { onUpdatePreferences(preferences.copy(themeMode = ThemeMode.DARK_SPORT)) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionCard(
                        title = "Material 3",
                        subtitle = "Chiaro / Scuro",
                        selected = !isSportTheme,
                        onClick = {
                            if (isSportTheme) {
                                onUpdatePreferences(preferences.copy(themeMode = ThemeMode.MATERIAL3_DARK))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isSportTheme) {
                    OmniFitSegmentedRow(
                        options = listOf("Chiaro", "Scuro"),
                        selectedIndex = if (preferences.themeMode == ThemeMode.MATERIAL3_DARK) 1 else 0,
                        onSelect = { idx ->
                            val next = if (idx == 0) ThemeMode.MATERIAL3_LIGHT else ThemeMode.MATERIAL3_DARK
                            onUpdatePreferences(preferences.copy(themeMode = next))
                        }
                    )
                }
            }

            // Effort Scale Card (RIR <-> RPE)
            OmniFitCard {
                OmniFitSectionLabel("Scala Sforzo Universale")
                OmniFitSegmentedRow(
                    options = listOf("RIR", "RPE"),
                    selectedIndex = if (preferences.effortScale == EffortScale.RPE) 1 else 0,
                    onSelect = { idx ->
                        val next = if (idx == 1) EffortScale.RPE else EffortScale.RIR
                        onUpdatePreferences(preferences.copy(effortScale = next))
                        onMessage("Scala sforzo impostata su ${next.name}.")
                    }
                )
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = t.accentSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Preset rapidi tastierino: ${preferences.effortScale.name} $presetsPreview · Conversione reversibile RIR = 10 − RPE (storico sempre intatto).",
                        color = t.accentSoftFg,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Timer & Session Preferences
            OmniFitCard {
                OmniFitSectionLabel("Timer & Seduta")
                SettingToggleRow(
                    title = "Suono fine recupero",
                    subtitle = "Avviso discreto con audio ducking su Spotify",
                    checked = preferences.timerSoundEnabled,
                    onCheckedChange = { onUpdatePreferences(preferences.copy(timerSoundEnabled = it)) }
                )
                SettingToggleRow(
                    title = "Vibrazione / Haptics",
                    subtitle = "Feedback tattile al completamento serie e recupero",
                    checked = preferences.timerVibrationEnabled,
                    onCheckedChange = { onUpdatePreferences(preferences.copy(timerVibrationEnabled = it)) }
                )
                SettingToggleRow(
                    title = "Schermo sempre attivo",
                    subtitle = "Impedisce lo spegnimento durante la seduta",
                    checked = preferences.keepScreenAwake,
                    onCheckedChange = { onUpdatePreferences(preferences.copy(keepScreenAwake = it)) }
                )
                SettingToggleRow(
                    title = "Diario sempre aperto",
                    subtitle = "Mostra automaticamente la cronologia sotto ogni esercizio",
                    checked = preferences.diaryAlwaysOpen,
                    onCheckedChange = { onUpdatePreferences(preferences.copy(diaryAlwaysOpen = it)) }
                )
            }

            // Calendar Sync
            OmniFitCard {
                OmniFitSectionLabel("Calendario")
                SettingToggleRow(
                    title = "Sync automatica \"Workout\"",
                    subtitle = "Invia le sedute salvate su Google Calendar (attivo da M5)",
                    checked = preferences.autoSyncCalendar,
                    onCheckedChange = { onUpdatePreferences(preferences.copy(autoSyncCalendar = it)) }
                )
            }

            // JSON Backup & Restore
            OmniFitCard {
                OmniFitSectionLabel("Backup & Dati Offline")
                Text(
                    text = "Esporta o ripristina profilo, preferenze, schede, mesocicli, storico e misure in formato JSON.",
                    color = t.muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OmniFitPillButton(
                        text = "Esporta JSON",
                        onClick = {
                            onExportBackup { json ->
                                clipboard.setText(AnnotatedString(json))
                                onMessage("Backup JSON copiato negli appunti (${json.length} byte).")
                            }
                        },
                        primary = false,
                        soft = true,
                        modifier = Modifier.weight(1f)
                    )
                    OmniFitPillButton(
                        text = "Importa JSON",
                        onClick = {
                            importText = clipboard.getText()?.text.orEmpty()
                            showImportDialog = true
                        },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Data Wipe / Reset
            OmniFitCard {
                OmniFitSectionLabel("Eliminazione Dati")
                Text(
                    text = "Ripulisci solo gli allenamenti registrati (mantenendo le schede) oppure azzera tutti i dati locali. Consigliato esportare prima un backup JSON.",
                    color = t.muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = logsCount > 0) { showConfirmClearLogs = true },
                        shape = RoundedCornerShape(999.dp),
                        color = t.surface2,
                        border = BorderStroke(
                            1.dp,
                            if (logsCount > 0) t.err.copy(alpha = 0.5f) else t.border
                        )
                    ) {
                        Text(
                            text = if (logsCount > 0) "Elimina allenamenti registrati ($logsCount)" else "Nessun allenamento registrato",
                            color = if (logsCount > 0) t.err else t.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showConfirmClearAll = true },
                        shape = RoundedCornerShape(999.dp),
                        color = t.err.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, t.err.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "Elimina tutti i dati locali",
                            color = t.err,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showConfirmClearLogs) {
        AlertDialog(
            onDismissRequest = { showConfirmClearLogs = false },
            containerColor = t.surface,
            title = { Text("Eliminare gli allenamenti?", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Verranno eliminati tutti i $logsCount allenamenti registrati (storico, diario, calendario, 1RM) e l'eventuale seduta in corso. Le tue schede e le misure resteranno intatte.",
                    color = t.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClearLogs = false
                        onClearWorkoutLogs()
                    }
                ) {
                    Text("Elimina allenamenti", color = t.err, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearLogs = false }) {
                    Text("Annulla", color = t.muted)
                }
            }
        )
    }

    if (showConfirmClearAll) {
        AlertDialog(
            onDismissRequest = { showConfirmClearAll = false },
            containerColor = t.surface,
            title = { Text("Eliminare TUTTI i dati?", color = t.err, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "Verranno eliminati definitivamente tutti gli allenamenti, le schede, la seduta in corso e le misure corporee salvate sul dispositivo. Questa operazione non può essere annullata.",
                    color = t.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClearAll = false
                        onClearAllData()
                    }
                ) {
                    Text("Elimina tutto", color = t.err, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearAll = false }) {
                    Text("Annulla", color = t.muted)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = t.surface,
            title = { Text("Importa backup JSON", color = t.text, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Incolla snapshot JSON") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = t.accent,
                        unfocusedBorderColor = t.border,
                        focusedTextColor = t.text,
                        unfocusedTextColor = t.text,
                        focusedLabelColor = t.accent,
                        unfocusedLabelColor = t.muted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportBackup(importText) { result ->
                            result.onSuccess { summary ->
                                showImportDialog = false
                                onMessage(summary)
                            }.onFailure { err ->
                                onMessage("JSON non valido: ${err.message ?: "errore di lettura"}")
                            }
                        }
                    }
                ) {
                    Text("Importa", color = t.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Annulla", color = t.muted)
                }
            }
        )
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(t.inputRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.inputRadius),
        color = if (selected) t.accentSoft else t.surface2,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) t.accent else t.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = if (selected) t.accentSoftFg else t.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = if (selected) t.accentSoftFg.copy(alpha = 0.8f) else t.muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val t = LocalOmniFitTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = t.muted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = t.accentFg,
                checkedTrackColor = t.accent,
                uncheckedThumbColor = t.muted,
                uncheckedTrackColor = t.surface2,
                uncheckedBorderColor = t.border
            )
        )
    }
}
