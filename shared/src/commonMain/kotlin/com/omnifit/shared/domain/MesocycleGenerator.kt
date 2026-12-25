package com.omnifit.shared.domain

import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.ProgramExercise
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

    fun defaultDaysForCount(
        count: Int,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<WorkoutDayTemplate> {
        val safe = count.coerceIn(1, 7)
        return (0 until safe).map { idx ->
            val code = ('A' + idx).toString()
            WorkoutDayTemplate(
                id = "tpl_${idx + 1}",
                name = "Giorno ${idx + 1}",
                dayCode = code,
                source = source
            )
        }
    }

    fun resizeTemplateDays(
        current: List<WorkoutDayTemplate>,
        targetCount: Int,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<WorkoutDayTemplate> {
        val safe = targetCount.coerceIn(1, 7)
        val preserved = current.take(safe).mapIndexed { idx, day ->
            val code = ('A' + idx).toString()
            day.copy(
                dayCode = code,
                source = source
            )
        }
        if (preserved.size == safe) return preserved
        val additions = (preserved.size until safe).map { idx ->
            val code = ('A' + idx).toString()
            WorkoutDayTemplate(
                id = "tpl_${idx + 1}_${code.lowercase()}",
                name = "Giorno ${idx + 1}",
                dayCode = code,
                source = source
            )
        }
        return preserved + additions
    }

    fun generateFreeWeek(
        templateDays: List<WorkoutDayTemplate>,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<MesocycleWeek> {
        val days = templateDays.mapIndexed { idx, tpl ->
            val code = ('A' + idx).toString()
            val normalizedName = tpl.name.trim().ifBlank { "Giorno ${idx + 1}" }
            val normalizedExercises = normalizeExercises(tpl.exercises, isDeload = false)
            tpl.copy(
                id = "free_${code}_$idx",
                name = normalizedName,
                dayCode = code,
                source = source,
                exercises = normalizedExercises
            )
        }
        return listOf(
            MesocycleWeek(
                weekNumber = 1,
                isDeload = false,
                days = days
            )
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
                val code = ('A' + idx).toString()
                val normalizedName = tpl.name.trim().ifBlank { "Giorno ${idx + 1}" }
                val adjustedExercises = normalizeExercises(tpl.exercises, isDeload = isDeload)
                tpl.copy(
                    id = "w${weekNumber}_${code}_$idx",
                    name = normalizedName,
                    dayCode = code,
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

    fun weekDayKey(weekNumber: Int, dayIndex: Int): String = "w${weekNumber}_$dayIndex"

    fun detectCustomizedWeekDayKeys(mesocycle: Mesocycle): Set<String> {
        if (!mesocycle.hasWeeks || mesocycle.templateDays.isEmpty() || mesocycle.weeks.isEmpty()) {
            return emptySet()
        }
        val baseline = generateWeeks(
            durationWeeks = mesocycle.weeks.size,
            templateDays = mesocycle.templateDays,
            deloadLastWeek = mesocycle.deloadLastWeek,
            source = mesocycle.source
        )
        val customized = mutableSetOf<String>()
        mesocycle.weeks.forEach { wk ->
            val baseWk = baseline.firstOrNull { it.weekNumber == wk.weekNumber } ?: return@forEach
            wk.days.forEachIndexed { dayIdx, day ->
                val baseDay = baseWk.days.getOrNull(dayIdx) ?: return@forEachIndexed
                if (wk.isDeload != baseWk.isDeload ||
                    exerciseSignature(day.exercises) != exerciseSignature(baseDay.exercises)
                ) {
                    customized += weekDayKey(wk.weekNumber, dayIdx)
                }
            }
        }
        return customized
    }

    fun reconcileWeeks(
        existingWeeks: List<MesocycleWeek>,
        customizedKeys: Set<String>,
        durationWeeks: Int,
        templateDays: List<WorkoutDayTemplate>,
        deloadLastWeek: Boolean,
        source: WorkoutSource = WorkoutSource.PERSONAL
    ): List<MesocycleWeek> {
        val baseline = generateWeeks(
            durationWeeks = durationWeeks,
            templateDays = templateDays,
            deloadLastWeek = deloadLastWeek,
            source = source
        )
        if (existingWeeks.isEmpty() || customizedKeys.isEmpty()) return baseline

        return baseline.map { baseWeek ->
            val prevWeek = existingWeeks.firstOrNull { it.weekNumber == baseWeek.weekNumber }
            if (prevWeek == null) {
                baseWeek
            } else {
                val hasCustomInWeek = baseWeek.days.indices.any { idx ->
                    weekDayKey(baseWeek.weekNumber, idx) in customizedKeys
                }
                val mergedDays = baseWeek.days.mapIndexed { dayIdx, baseDay ->
                    val key = weekDayKey(baseWeek.weekNumber, dayIdx)
                    val prevDay = prevWeek.days.getOrNull(dayIdx)
                    if (key in customizedKeys && prevDay != null) {
                        val enrichedExercises = prevDay.exercises.map { prevEx ->
                            val baseMatch = baseDay.exercises.firstOrNull { b ->
                                b.id == prevEx.id ||
                                    (b.catalogId != null && b.catalogId == prevEx.catalogId) ||
                                    b.name.equals(prevEx.name, ignoreCase = true)
                            }
                            if (baseMatch == null) {
                                prevEx
                            } else {
                                prevEx.copy(
                                    fixedNote = if (prevEx.fixedNote.isBlank() && baseMatch.fixedNote.isNotBlank()) baseMatch.fixedNote else prevEx.fixedNote,
                                    rirTarget = prevEx.rirTarget ?: baseMatch.rirTarget
                                )
                            }
                        }
                        prevDay.copy(
                            id = baseDay.id,
                            name = baseDay.name,
                            dayCode = baseDay.dayCode,
                            source = source,
                            exercises = enrichedExercises
                        )
                    } else {
                        baseDay
                    }
                }
                baseWeek.copy(
                    isDeload = if (hasCustomInWeek) prevWeek.isDeload else baseWeek.isDeload,
                    days = mergedDays
                )
            }
        }
    }

    fun normalizeExercises(
        exercises: List<ProgramExercise>,
        isDeload: Boolean
    ): List<ProgramExercise> = exercises.mapIndexed { exIdx, ex ->
        val nextSets = if (isDeload) (ex.setsCount - 1).coerceAtLeast(1) else ex.setsCount.coerceAtLeast(1)
        val clearedSuperset = if (exIdx == exercises.lastIndex) false else ex.supersetWithNext
        ex.copy(
            setsCount = nextSets,
            supersetWithNext = clearedSuperset
        )
    }

    private fun exerciseSignature(exercises: List<ProgramExercise>): List<String> =
        exercises.map { ex ->
            listOf(
                ex.name.trim(),
                ex.catalogId.orEmpty(),
                ex.setsCount.toString(),
                ex.repsSpec.trim(),
                ex.restSec.toString(),
                ex.rirTarget?.toString().orEmpty(),
                ex.tempo.orEmpty().trim(),
                ex.isBodyweight.toString(),
                ex.isTimed.toString(),
                ex.targetSec?.toString().orEmpty(),
                ex.fixedNote.trim(),
                ex.supersetWithNext.toString()
            ).joinToString("|")
        }
}
