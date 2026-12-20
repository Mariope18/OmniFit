package com.omnifit.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.shared.domain.EffortScaleConverter
import com.omnifit.shared.domain.OneRmCalculator
import com.omnifit.shared.model.DefaultCatalog
import com.omnifit.shared.model.EffortScale

private val DarkSportBg = Color(0xFF08090C)
private val DarkSportSurface = Color(0xFF12151C)
private val DarkSportBorder = Color(0xFF232936)
private val VoltLime = Color(0xFFC8FF2E)
private val TextPrimary = Color(0xFFF5F7FA)
private val TextMuted = Color(0xFF8B95A7)

private val OmniFitDarkSportScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = Color(0xFF0A0D00),
    background = DarkSportBg,
    onBackground = TextPrimary,
    surface = DarkSportSurface,
    onSurface = TextPrimary,
    outline = DarkSportBorder
)

@Composable
fun App() {
    val catalogSize = DefaultCatalog.exercises.size
    val sample1Rm = OneRmCalculator.calculateEpleyRir(weightKg = 18.0, reps = 8, rir = 2.0)
    val rirPresets = EffortScaleConverter.quickPresets(EffortScale.RIR)
        .joinToString(" / ") { EffortScaleConverter.formatEffortNumber(it) }

    MaterialTheme(colorScheme = OmniFitDarkSportScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkSportBg)
                .safeDrawingPadding()
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = VoltLime.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "MILESTONE 1 · CORE KMP ATTIVO",
                        color = VoltLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "OmniFit",
                        color = TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Architettura Kotlin Multiplatform pronta per Android e iOS.",
                        color = TextMuted,
                        fontSize = 15.sp
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSportSurface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, DarkSportBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StatusRow("Catalogo base", "$catalogSize esercizi")
                        StatusRow("Parser Keep", "Bidirezionale + Superset")
                        StatusRow("Scala sforzo", "RIR $rirPresets ↔ RPE")
                        StatusRow(
                            "Motore 1RM (es. 18kg×8@2)",
                            sample1Rm?.let { "${it.roundedKg} kg" } ?: "—"
                        )
                        StatusRow("Composizione corporea", "U.S. Navy (Uomo / Donna)")
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSportSurface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, DarkSportBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PROSSIMO PASSO · M2",
                            color = VoltLime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Storage offline (Room KMP + DataStore), temi Dark Sportivo e Material 3 Expressive, Bottom Nav 4 tab, Profilo e Impostazioni.",
                            color = TextMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
