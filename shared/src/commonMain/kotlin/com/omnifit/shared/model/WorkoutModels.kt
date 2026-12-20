package com.omnifit.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class WorkoutSource {
    PERSONAL,
    COACH
}

@Serializable
enum class LcaTrafficLight {
    GREEN,
    YELLOW,
    RED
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
    val coachWeekNotes: String? = null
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
    val createdAtEpochMs: Long = 0L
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
