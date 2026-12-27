package com.omnifit.shared.domain

import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource

data class ExerciseDiaryRow(
    val logId: String,
    val completedAtEpochMs: Long,
    val mesocycleId: String?,
    val weekNumber: Int?,
    val workoutName: String,
    val maxWeightKg: Double?,
    val repsSummary: String,
    val representativeRir: Double?,
    val todayNote: String,
    val bestOneRm: OneRmEstimate?
)

data class PreviousSetHint(
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?
)

data class OneRmProgressPoint(
    val logId: String,
    val completedAtEpochMs: Long,
    val label: String,
    val source: WorkoutSource,
    val estimate: OneRmEstimate
)

object ExerciseHistoryResolver {
    private val WEEK_PREFIX_REGEX = Regex("^w\\d+_", RegexOption.IGNORE_CASE)

    fun canonicalKey(catalogId: String?, name: String): String {
        val cid = catalogId?.trim().orEmpty()
        return if (cid.isNotEmpty()) cid else "name:${CatalogMatcher.normalizeText(name)}"
    }

    /**
     * Normalizes a workout day id so the same day slot across different weeks
     * of a multi-week scheda (e.g. "w1_B_1" and "w2_B_1") shares the same key,
     * while distinct days ("w1_A_0" vs "w1_B_1", or "free_A_0" vs "free_B_1") stay distinct.
     */
    fun canonicalDayKey(workoutDayId: String): String =
        workoutDayId.trim().replaceFirst(WEEK_PREFIX_REGEX, "")

    private fun matchesDayFilter(log: WorkoutSessionLog, mesocycleIdFilter: String?, workoutDayIdFilter: String?): Boolean {
        val mesoOk = mesocycleIdFilter == null || log.mesocycleId == mesocycleIdFilter
        val dayOk = workoutDayIdFilter == null || canonicalDayKey(log.workoutDayId) == canonicalDayKey(workoutDayIdFilter)
        return mesoOk && dayOk
    }

    fun diaryForExercise(
        catalogId: String?,
        name: String,
        logs: List<WorkoutSessionLog>,
        mesocycleIdFilter: String? = null,
        workoutDayIdFilter: String? = null
    ): List<ExerciseDiaryRow> {
        val targetKey = canonicalKey(catalogId, name)
        return logs
            .asSequence()
            .filter { matchesDayFilter(it, mesocycleIdFilter, workoutDayIdFilter) }
            .sortedBy { it.completedAtEpochMs }
            .mapNotNull { log ->
                val matched = log.exercises.firstOrNull { ex ->
                    canonicalKey(ex.catalogId, ex.name) == targetKey
                } ?: return@mapNotNull null

                val completedSets = matched.sets.filter { it.completed }
                if (completedSets.isEmpty() && matched.todayNote.isBlank()) {
                    return@mapNotNull null
                }

                val maxWeightKg = if (matched.isTimed) {
                    null
                } else {
                    completedSets.mapNotNull { it.weightKg?.takeIf { w -> w > 0.0 } }.maxOrNull()
                }
                val repsSummary = completedSets.joinToString("·") { set ->
                    if (matched.isTimed) {
                        "${set.durationSec ?: set.reps ?: 0}s"
                    } else {
                        "${set.reps ?: 0}"
                    }
                }
                val representativeRir = completedSets.lastOrNull { it.rir != null }?.rir
                val bestOneRm = OneRmCalculator.bestEstimateForSets(
                    sets = completedSets,
                    isBodyweight = matched.isBodyweight,
                    isTimed = matched.isTimed
                )

                ExerciseDiaryRow(
                    logId = log.id,
                    completedAtEpochMs = log.completedAtEpochMs,
                    mesocycleId = log.mesocycleId,
                    weekNumber = log.weekNumber,
                    workoutName = log.workoutName,
                    maxWeightKg = maxWeightKg,
                    repsSummary = repsSummary,
                    representativeRir = representativeRir,
                    todayNote = matched.todayNote,
                    bestOneRm = bestOneRm
                )
            }
            .toList()
    }

    fun previousPlaceholdersForExercise(
        exercise: ProgramExercise,
        logs: List<WorkoutSessionLog>,
        mesocycleIdFilter: String? = null,
        workoutDayIdFilter: String? = null
    ): List<PreviousSetHint> {
        val targetKey = canonicalKey(exercise.catalogId, exercise.name)
        val count = exercise.setsCount.coerceAtLeast(1)

        val latestMatchedSets = logs
            .asSequence()
            .filter { matchesDayFilter(it, mesocycleIdFilter, workoutDayIdFilter) }
            .sortedByDescending { it.completedAtEpochMs }
            .mapNotNull { log ->
                log.exercises.firstOrNull { ex ->
                    canonicalKey(ex.catalogId, ex.name) == targetKey && ex.sets.any { it.completed }
                }?.let { ex -> ex to ex.sets.filter { it.completed }.sortedBy { it.setNumber } }
            }
            .firstOrNull()

        if (latestMatchedSets == null) {
            return (1..count).map {
                PreviousSetHint(
                    weightKg = if (exercise.isTimed) null else exercise.previousWeightHintKg?.takeIf { it > 0.0 },
                    reps = null,
                    rir = exercise.rirTarget
                )
            }
        }

        val (loggedEx, completedSets) = latestMatchedSets
        val fallback = completedSets.last()
        return (1..count).map { setNum ->
            val set = completedSets.firstOrNull { it.setNumber == setNum }
                ?: completedSets.getOrNull(setNum - 1)
                ?: fallback
            val repOrSec = if (exercise.isTimed || loggedEx.isTimed) {
                set.durationSec ?: set.reps
            } else {
                set.reps
            }
            PreviousSetHint(
                weightKg = if (exercise.isTimed || loggedEx.isTimed) null else set.weightKg?.takeIf { it > 0.0 },
                reps = repOrSec,
                rir = set.rir ?: exercise.rirTarget
            )
        }
    }

    fun oneRmSeriesForExercise(
        catalogId: String,
        logs: List<WorkoutSessionLog>
    ): List<OneRmProgressPoint> {
        val targetKey = canonicalKey(catalogId, "")
        return logs
            .asSequence()
            .sortedBy { it.completedAtEpochMs }
            .mapNotNull { log ->
                val matched = log.exercises.firstOrNull { ex ->
                    canonicalKey(ex.catalogId, ex.name) == targetKey
                } ?: return@mapNotNull null

                val best = OneRmCalculator.bestEstimateForSets(
                    sets = matched.sets,
                    isBodyweight = matched.isBodyweight,
                    isTimed = matched.isTimed
                ) ?: return@mapNotNull null

                val label = log.weekNumber?.let { "S$it" } ?: log.workoutName.take(6)
                OneRmProgressPoint(
                    logId = log.id,
                    completedAtEpochMs = log.completedAtEpochMs,
                    label = label,
                    source = log.source,
                    estimate = best
                )
            }
            .toList()
    }
}
