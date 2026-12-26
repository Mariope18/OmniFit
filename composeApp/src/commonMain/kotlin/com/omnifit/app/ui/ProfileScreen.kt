package com.omnifit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.platform.rememberAvatarPickerLauncher
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitAvatar
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.app.theme.OmniFitSegmentedRow
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.UserProfile

@Composable
fun ProfileScreen(
    profile: UserProfile,
    sessionsCount: Int,
    measurementsCount: Int,
    catalogCount: Int,
    onBack: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onModeChange: (AppMode) -> Unit,
    onToggleCoachEnabledDebug: (Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    val t = LocalOmniFitTokens.current
    var name by remember { mutableStateOf(profile.displayName) }
    var heightText by remember { mutableStateOf(profile.heightCm?.let { formatNumberClean(it) }.orEmpty()) }
    var ageText by remember { mutableStateOf(profile.age?.toString().orEmpty()) }
    var sex by remember { mutableStateOf(profile.sex) }
    var equipment by remember { mutableStateOf(profile.equipmentNotes) }
    var clinical by remember { mutableStateOf(profile.clinicalNotes) }
    var avatarUri by remember { mutableStateOf(profile.avatarUri) }
    var versionTaps by remember { mutableIntStateOf(0) }

    LaunchedEffect(profile.avatarUri) {
        avatarUri = profile.avatarUri
    }

    val pickAvatar = rememberAvatarPickerLauncher { pickedPath ->
        avatarUri = pickedPath
        onSaveProfile(profile.copy(avatarUri = pickedPath))
        onMessage("Foto profilo aggiornata.")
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
        // Header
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
                text = "Profilo",
                color = t.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            OmniFitPillButton(
                text = "Salva",
                onClick = {
                    val parsedHeight = heightText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
                    val parsedAge = ageText.toIntOrNull()?.takeIf { it in 10..110 }
                    onSaveProfile(
                        profile.copy(
                            displayName = name.trim().ifBlank { "Atleta" },
                            avatarUri = avatarUri,
                            heightCm = parsedHeight,
                            age = parsedAge,
                            sex = sex,
                            equipmentNotes = equipment.trim(),
                            clinicalNotes = clinical.trim()
                        )
                    )
                    onMessage("Profilo salvato offline.")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar Card
            OmniFitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        OmniFitAvatar(
                            displayName = name.ifBlank { profile.displayName },
                            avatarUri = avatarUri,
                            size = 76.dp,
                            onClick = pickAvatar
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(t.accent)
                                .clickable(onClick = pickAvatar),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Scegli foto",
                                tint = t.accentFg,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = name.ifBlank { "Atleta" },
                            color = t.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OmniFitPillButton(
                                text = "Cambia foto",
                                onClick = pickAvatar,
                                primary = false,
                                soft = true
                            )
                            if (!avatarUri.isNullOrBlank()) {
                                OmniFitPillButton(
                                    text = "Rimuovi",
                                    onClick = {
                                        avatarUri = null
                                        onSaveProfile(profile.copy(avatarUri = null))
                                        onMessage("Foto profilo rimossa.")
                                    },
                                    primary = false
                                )
                            }
                        }
                    }
                }
            }

            // Conditional Mode Switch (ONLY shown when coachEnabled == true)
            if (profile.coachEnabled) {
                OmniFitCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = t.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        OmniFitSectionLabel("Modalità d'uso")
                    }
                    OmniFitSegmentedRow(
                        options = listOf("Personale", "Coach"),
                        selectedIndex = if (profile.activeMode == AppMode.COACH) 1 else 0,
                        onSelect = { idx ->
                            val next = if (idx == 1) AppMode.COACH else AppMode.PERSONAL
                            onModeChange(next)
                            onMessage(if (next == AppMode.COACH) "Modalità Coach attiva." else "Modalità Personale attiva.")
                        }
                    )
                    Text(
                        text = if (profile.activeMode == AppMode.COACH) {
                            "Visualizzi programmazione, target e note del Coach. I programmi Personali restano separati."
                        } else {
                            "Gestisci liberamente le tue schede e mesocicli. Diario, 1RM e Misure restano unificati."
                        },
                        color = t.muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            // Athlete Data
            OmniFitCard {
                OmniFitSectionLabel("Dati Atleta · Formula U.S. Navy")

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome utente") },
                    singleLine = true,
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Sesso biologico", color = t.muted, fontSize = 12.sp)
                OmniFitSegmentedRow(
                    options = listOf("Uomo", "Donna"),
                    selectedIndex = if (sex == BiologicalSex.FEMALE) 1 else 0,
                    onSelect = { idx -> sex = if (idx == 1) BiologicalSex.FEMALE else BiologicalSex.MALE }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Altezza (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(t.inputRadius),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text("Età (opzionale)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(t.inputRadius),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = { Text("Attrezzatura disponibile") },
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                OutlinedTextField(
                    value = clinical,
                    onValueChange = { clinical = it },
                    label = { Text("Note cliniche / articolari") },
                    shape = RoundedCornerShape(t.inputRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }

            // Stats Glance
            OmniFitCard {
                OmniFitSectionLabel("Riepilogo Atleta (Offline)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(label = "Sedute", value = sessionsCount.toString(), modifier = Modifier.weight(1f))
                    StatTile(label = "Misure", value = measurementsCount.toString(), modifier = Modifier.weight(1f))
                    StatTile(label = "Esercizi", value = catalogCount.toString(), modifier = Modifier.weight(1f))
                }
            }

            // Account card (ready for Firebase M5)
            OmniFitCard(tonal = true) {
                OmniFitSectionLabel("Account Google")
                Text(
                    text = "Profilo locale attivo offline. L'accesso Google e la sincronizzazione Firebase verranno attivati nella Milestone 5.",
                    color = t.muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            // Discreet version footer (5 taps toggle coachEnabled for local testing prior to M5 Firebase)
            Text(
                text = "OmniFit v0.4.16-test",
                color = t.muted.copy(alpha = 0.65f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val next = versionTaps + 1
                        if (next >= 5) {
                            versionTaps = 0
                            val toggled = !profile.coachEnabled
                            onToggleCoachEnabledDebug(toggled)
                            onMessage(
                                if (toggled) "Test locale: modalità Coach sbloccata nel Profilo."
                                else "Test locale: modalità Coach nascosta (default utenti)."
                            )
                        } else {
                            versionTaps = next
                        }
                    }
                    .padding(vertical = 12.dp)
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(t.inputRadius),
        color = t.surface2,
        border = BorderStroke(1.dp, t.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, color = t.accent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = label, color = t.muted, fontSize = 11.sp)
        }
    }
}

private fun formatNumberClean(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else value.toString()
}
