package com.omnifit.shared.domain

import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource

enum class SplitPreset(val label: String) {
    ABA("A-B-A"),
    UPPER_LOWER("Upper-Lower"),
    PPL("Push-Pull-Legs"),
    CUSTOM("Personalizzato")
}

object MesocycleGenerator {
    fun defaultTemplateDaysForSplit(
        preset: SplitPreset,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<WorkoutDayTemplate> = when (preset) {
        SplitPreset.ABA -> listOf(
            WorkoutDayTemplate(id = "tpl_a", name = "Seduta A", dayCode = "A", source = source),
            WorkoutDayTemplate(id = "tpl_b", name = "Seduta B", dayCode = "B", source = source)
        )
        SplitPreset.UPPER_LOWER -> listOf(
            WorkoutDayTemplate(id = "tpl_a", name = "Upper A", dayCode = "A", source = source),
            WorkoutDayTemplate(id = "tpl_b", name = "Lower B", dayCode = "B", source = source),
            WorkoutDayTemplate(id = "tpl_c", name = "Upper C", dayCode = "C", source = source),
            WorkoutDayTemplate(id = "tpl_d", name = "Lower D", dayCode = "D", source = source)
        )
        SplitPreset.PPL -> listOf(
            WorkoutDayTemplate(id = "tpl_a", name = "Push", dayCode = "A", source = source),
            WorkoutDayTemplate(id = "tpl_b", name = "Pull", dayCode = "B", source = source),
            WorkoutDayTemplate(id = "tpl_c", name = "Legs", dayCode = "C", source = source)
        )
        SplitPreset.CUSTOM -> listOf(
            WorkoutDayTemplate(id = "tpl_a", name = "Seduta A", dayCode = "A", source = source)
        )
    }

    fun generateWeeks(
        durationWeeks: Int,
        templateDays: List<WorkoutDayTemplate>,
        deloadLastWeek: Boolean,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<MesocycleWeek> {
        val safeWeeks = durationWeeks.coerceIn(1, 16)
        return (1..safeWeeks).map { weekNumber ->
            val isDeload = deloadLastWeek && safeWeeks >= 2 && weekNumber == safeWeeks
            val days = templateDays.mapIndexed { idx, tpl ->
                val adjustedExercises = tpl.exercises.mapIndexed { exIdx, ex ->
                    val nextSets = if (isDeload) (ex.setsCount - 1).coerceAtLeast(1) else ex.setsCount.coerceAtLeast(1)
                    val clearedSuperset = if (exIdx == tpl.exercises.lastIndex) false else ex.supersetWithNext
                    ex.copy(
                        setsCount = nextSets,
                        supersetWithNext = clearedSuperset
                    )
                }
                tpl.copy(
                    id = "w${weekNumber}_${tpl.dayCode}_$idx",
                    source = source,
                    exercises = adjustedExercises
                )
            }
            MesocycleWeek(
                weekNumber = weekNumber,
                isDeload = isDeload,
                days = days
            )
        }
    }
}
