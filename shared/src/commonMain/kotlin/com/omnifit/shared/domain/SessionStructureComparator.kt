package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveWorkoutRef
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate

object SessionStructureComparator {

    fun resolveBaseExercises(
        ref: ActiveWorkoutRef,
        schede: List<Mesocycle>,
        templates: List<WorkoutDayTemplate> = emptyList()
    ): List<ProgramExercise>? {
        if (ref.mesocycleId != null) {
            val scheda = schede.firstOrNull { it.id == ref.mesocycleId } ?: return null
            val week = scheda.weeks.firstOrNull { it.weekNumber == ref.weekNumber }
                ?: scheda.weeks.firstOrNull()
                ?: return null
            val day = week.days.firstOrNull { it.id == ref.dayId } ?: return null
            return day.exercises
        }
        if (ref.singleTemplateId != null) {
            return templates.firstOrNull { it.id == ref.singleTemplateId }?.exercises
        }
        return null
    }

    fun hasStructuralChanges(
        draft: ActiveSessionDraft,
        baseExercises: List<ProgramExercise>?
    ): Boolean {
        if (baseExercises == null) return draft.structureModified
        if (draft.exercises.size != baseExercises.size) return true

        for (i in baseExercises.indices) {
            val dEx = draft.exercises[i]
            val bEx = baseExercises[i]
            val sameIdentity = ExerciseHistoryResolver.canonicalKey(dEx.programExercise.catalogId, dEx.programExercise.name) ==
                ExerciseHistoryResolver.canonicalKey(bEx.catalogId, bEx.name)
            if (!sameIdentity || dEx.sets.size != bEx.setsCount) {
                return true
            }
        }
        return false
    }
}
