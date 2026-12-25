package com.omnifit.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class WorkoutSource {
    PERSONAL,
    COACH
}

@Serializable
enum class LcaTrafficLight(val label: String, val rule: String) {
    GREEN("Verde", "Nessun dolore o fastidio: segui la progressione completa del programma."),
    YELLOW("Giallo", "Fastidio lieve (≤ 3/10): mantieni i carichi senza aumentare e controlla il ROM."),
    RED("Rosso", "Dolore o gonfiore: sospendi i carichi sulle gambe e avvisa il Coach.")
}

@Serializable
data class ProgramExercise(
    val id: String,
    val catalogId: String? = null,
    val name: String,
    val setsCount: Int = 3,
    val repsSpec: String = "8-10",
    val restSec: Int = 90,
    val rirTarget: Double? = null,
    val tempo: String? = null,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val targetSec: Int? = null,
    val isUnilateral: Boolean = false,
    val fixedNote: String = "",
    val ptTargetLabel: String? = null,
    val supersetWithNext: Boolean = false,
    val previousWeightHintKg: Double? = null
)

@Serializable
data class WorkoutDayTemplate(
    val id: String,
    val name: String,
    val source: WorkoutSource = WorkoutSource.PERSONAL,
    val exercises: List<ProgramExercise> = emptyList(),
    val coachWeekNotes: String? = null,
    val dayCode: String = "A",
    val warmupNote: String = ""
)

@Serializable
data class MesocycleWeek(
    val weekNumber: Int,
    val isDeload: Boolean = false,
    val days: List<WorkoutDayTemplate> = emptyList()
)

@Serializable
data class Mesocycle(
    val id: String,
    val name: String,
    val source: WorkoutSource = WorkoutSource.PERSONAL,
    val weeks: List<MesocycleWeek> = emptyList(),
    val isActive: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val splitName: String = "A-B-A",
    val deloadLastWeek: Boolean = false,
    val templateDays: List<WorkoutDayTemplate> = emptyList(),
    val selectedWeek: Int = 1,
    val hasWeeks: Boolean = true
)

@Serializable
data class LoggedSet(
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSec: Int? = null,
    val rir: Double? = null,
    val completed: Boolean = false
)

@Serializable
data class LoggedExercise(
    val exerciseId: String,
    val catalogId: String? = null,
    val name: String,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val todayNote: String = "",
    val sets: List<LoggedSet> = emptyList()
)

@Serializable
data class WorkoutSessionLog(
    val id: String,
    val source: WorkoutSource,
    val mesocycleId: String? = null,
    val weekNumber: Int? = null,
    val workoutDayId: String,
    val workoutName: String,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long,
    val durationSec: Int,
    val sessionNote: String = "",
    val lcaStatus: LcaTrafficLight? = null,
    val exercises: List<LoggedExercise> = emptyList()
)

@Serializable
enum class ActiveWorkoutKind {
    SINGLE,
    MESOCYCLE,
    COACH
}

@Serializable
data class ActiveWorkoutRef(
    val kind: ActiveWorkoutKind,
    val singleTemplateId: String? = null,
    val mesocycleId: String? = null,
    val weekNumber: Int? = null,
    val dayId: String? = null
)

@Serializable
data class ActiveSetDraft(
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val rir: Double? = null,
    val prevWeightKg: Double? = null,
    val prevReps: Int? = null,
    val prevRir: Double? = null,
    val completed: Boolean = false
)

@Serializable
data class ActiveExerciseDraft(
    val programExercise: ProgramExercise,
    val todayNote: String = "",
    val sets: List<ActiveSetDraft> = emptyList()
)

@Serializable
data class ActiveSessionDraft(
    val ref: ActiveWorkoutRef,
    val title: String,
    val source: WorkoutSource,
    val startedAtEpochMs: Long,
    val sessionNote: String = "",
    val lcaStatus: LcaTrafficLight = LcaTrafficLight.GREEN,
    val structureModified: Boolean = false,
    val exercises: List<ActiveExerciseDraft> = emptyList(),
    val accumulatedElapsedSec: Int = 0,
    val timerRunningSinceEpochMs: Long? = null
)
