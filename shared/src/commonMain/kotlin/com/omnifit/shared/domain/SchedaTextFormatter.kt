package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle

object SchedaTextFormatter {
    fun formatSchedaText(
        scheda: Mesocycle,
        weekNumber: Int? = null,
        effortScale: EffortScale = EffortScale.RIR
    ): String {
        val targetWeek = weekNumber?.let { wn ->
            scheda.weeks.firstOrNull { it.weekNumber == wn }
        } ?: scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }
            ?: scheda.weeks.firstOrNull()

        val days = targetWeek?.days?.takeIf { it.isNotEmpty() } ?: scheda.templateDays

        val header = if (scheda.hasWeeks && targetWeek != null) {
            "${scheda.name} — Settimana ${targetWeek.weekNumber}" +
                if (targetWeek.isDeload) " (Scarico)" else ""
        } else {
            "${scheda.name} — Scheda libera"
        }

        if (days.isEmpty()) {
            return "$header\n\n(Nessuna giornata configurata)"
        }

        val dayBlocks = days.map { day ->
            buildString {
                append("[${day.name}]")
                if (day.warmupNote.isNotBlank()) {
                    append("\nRiscaldamento: ${day.warmupNote.trim()}")
                }
                val coachNotes = day.coachWeekNotes?.trim()
                if (!coachNotes.isNullOrBlank()) {
                    append("\nNote Coach: $coachNotes")
                }
                append("\n")
                if (day.exercises.isEmpty()) {
                    append("(Nessun esercizio)")
                } else {
                    append(KeepWorkoutParser.serializeToKeepText(day.exercises, effortScale))
                }
            }
        }

        return "$header\n\n${dayBlocks.joinToString("\n\n")}"
    }
}
