package com.omnifit.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitCard
import com.omnifit.app.theme.OmniFitPillButton
import com.omnifit.app.theme.OmniFitSectionLabel
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.OneRmCalculator
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile

@Composable
fun OggiTabScreen(
    profile: UserProfile,
    preferences: UserPreferences,
    catalogCount: Int,
    templatesCount: Int,
    mesocyclesCount: Int,
    logsCount: Int,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val modeLabel = if (profile.coachEnabled && profile.activeMode == AppMode.COACH) "Coach" else "Personale"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OmniFitCard {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = t.accentSoft
            ) {
                Text(
                    text = "M2 · STORAGE OFFLINE ATTIVO · $modeLabel".uppercase(),
                    color = t.accentSoftFg,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "Ciao, ${profile.displayName}",
                color = t.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Room KMP (SQLite) e DataStore sono attivi offline. Profilo, tema, scala ${preferences.effortScale.name} e foto salvati sul dispositivo.",
                color = t.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniFitPillButton(text = "Apri Profilo", onClick = onOpenProfile, soft = true, primary = false, modifier = Modifier.weight(1f))
                OmniFitPillButton(text = "Impostazioni", onClick = onOpenSettings, primary = false, modifier = Modifier.weight(1f))
            }
        }

        OmniFitCard {
            OmniFitSectionLabel(if (modeLabel == "Coach") "Programmazione Coach" else "I tuoi programmi ($modeLabel)")
            StatusMetricRow("Mesocicli salvati", "$mesocyclesCount")
            StatusMetricRow("Schede singole", "$templatesCount")
            StatusMetricRow("Esercizi a catalogo", "$catalogCount")
            StatusMetricRow("Sedute nel diario", "$logsCount")
        }

        OmniFitCard(tonal = true) {
            OmniFitSectionLabel("In arrivo nella Milestone 3")
            Text(
                text = "Editor bidirezionale Card ↔ Testo Keep, Wizard Mesociclo in 3 passi e schermata Seduta completa con tastierino rapido e cronometro isometrico.",
                color = t.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
fun SedutaTabScreen(
    profile: UserProfile,
    templatesCount: Int,
    mesocyclesCount: Int
) {
    val t = LocalOmniFitTokens.current
    val isCoach = profile.coachEnabled && profile.activeMode == AppMode.COACH
    val hasPrograms = templatesCount > 0 || mesocyclesCount > 0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OmniFitCard {
            OmniFitSectionLabel(if (isCoach) "Seduta Coach" else "Seduta Personale")
            if (!hasPrograms) {
                Text(
                    text = "Nessuna scheda attiva",
                    color = t.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isCoach) {
                        "Quando il Coach pubblicherà il tuo mesociclo (M6), troverai qui esercizi, target PT e Semaforo LCA."
                    } else {
                        "Non hai ancora creato schede o mesocicli in modalità Personale. Nessun fallback sulla modalità Coach."
                    },
                    color = t.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            } else {
                Text(
                    text = "Pronto per allenarti ($templatesCount schede · $mesocyclesCount mesocicli)",
                    color = t.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Il logger serie con tastierino rapido, Superset, 3 livelli di note e Diario inline arriverà nella Milestone 3.",
                    color = t.muted,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun ProgressiTabScreen(
    preferences: UserPreferences
) {
    val t = LocalOmniFitTokens.current
    val sample = OneRmCalculator.calculateEpleyRir(weightKg = 18.0, reps = 8, rir = 2.0)
    val displayEffort = EffortScaleConverter.formatEffortNumber(
        EffortScaleConverter.toDisplayValue(2.0, preferences.effortScale)
    )
    val presets = EffortScaleConverter.quickPresets(preferences.effortScale)
        .joinToString(" / ") { EffortScaleConverter.formatEffortNumber(it) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OmniFitCard {
            OmniFitSectionLabel("Progressi · Solo 1RM stimato")
            Text(
                text = "Scala attiva: ${preferences.effortScale.name}",
                color = t.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Esempio Epley adattato: 18 kg × 8 @ ${preferences.effortScale.name} $displayEffort → ${sample?.roundedKg ?: "—"} kg 1RM stimato (arrotondato a 0,5 kg).",
                color = t.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Text(
                text = "Preset rapidi tastierino: ${preferences.effortScale.name} $presets",
                color = t.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun MisureTabScreen(
    profile: UserProfile,
    measurementsCount: Int,
    onOpenProfile: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    val sexLabel = if (profile.sex == BiologicalSex.FEMALE) "Donna" else "Uomo"
    val requiredFields = if (profile.sex == BiologicalSex.FEMALE) {
        "Peso, Collo, Vita, Fianchi"
    } else {
        "Peso, Collo, Addome"
    }
    val hasHeight = profile.heightCm != null && profile.heightCm!! > 0.0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OmniFitCard {
            OmniFitSectionLabel("Composizione Corporea (U.S. Navy)")
            Text(
                text = if (hasHeight) {
                    "Profilo pronto · $sexLabel · ${profile.heightCm!!.toInt()} cm"
                } else {
                    "Inserisci la tua altezza nel Profilo"
                },
                color = t.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Misure base richieste ($sexLabel): $requiredFields. Rilevazioni salvate in SQLite: $measurementsCount.",
                color = t.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            if (!hasHeight) {
                OmniFitPillButton(text = "Vai al Profilo", onClick = onOpenProfile, soft = true, primary = false)
            }
        }
    }
}

@Composable
private fun StatusMetricRow(label: String, value: String) {
    val t = LocalOmniFitTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = t.muted, fontSize = 13.sp)
        Text(text = value, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
