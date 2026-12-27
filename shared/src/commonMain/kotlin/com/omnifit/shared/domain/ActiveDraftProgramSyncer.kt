package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveExerciseDraft
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveSetDraft
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog

object ActiveDraftProgramSyncer {

    fun syncDraftWithMesocycle(
        draft: ActiveSessionDraft,
        scheda: Mesocycle,
        logs: List<WorkoutSessionLog>
    ): ActiveSessionDraft {
        if (draft.ref.mesocycleId != scheda.id) return draft

        val targetWeek = draft.ref.weekNumber?.let { wn ->
            scheda.weeks.firstOrNull { it.weekNumber == wn }
        } ?: scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }
            ?: scheda.weeks.firstOrNull()
            ?: return draft

        val targetDay = draft.ref.dayId?.let { did ->
            targetWeek.days.firstOrNull { it.id == did }
        } ?: targetWeek.days.firstOrNull()
            ?: return draft

        val hasAnyProgress = draft.structureModified ||
            SessionStopwatch.hasStarted(draft) ||
            draft.exercises.any { ex ->
                ex.todayNote.isNotBlank() ||
                    ex.sets.any { it.completed || it.weightKg != null || it.reps != null }
            }

        if (!hasAnyProgress) {
            val dayFilter = draft.ref.dayId ?: draft.ref.singleTemplateId
            val rebuiltExercises = targetDay.exercises.map { pe ->
                val hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(
                    exercise = pe,
                    logs = logs,
                    mesocycleIdFilter = draft.ref.mesocycleId,
                    workoutDayIdFilter = dayFilter
                )
                ActiveExerciseDraft(
                    programExercise = pe,
                    sets = hints.mapIndexed { idx, h ->
                        val preselectedRir = pe.rirTarget ?: h.rir ?: 2.0
                        ActiveSetDraft(
                            setNumber = idx + 1,
                            rir = preselectedRir,
                            prevWeightKg = h.weightKg,
                            prevReps = h.reps,
                            prevRir = h.rir ?: pe.rirTarget
                        )
                    }
                )
            }
            return draft.copy(exercises = rebuiltExercises)
        }

        val updatedExercises = draft.exercises.mapIndexed { idx, exDraft ->
            val match = findMatchingExercise(exDraft.programExercise, idx, targetDay.exercises)
                ?: return@mapIndexed exDraft

            val mergedPe = exDraft.programExercise.copy(
                name = match.name,
                repsSpec = match.repsSpec,
                restSec = match.restSec,
                rirTarget = match.rirTarget,
                tempo = match.tempo,
                isBodyweight = match.isBodyweight,
                isTimed = match.isTimed,
                targetSec = match.targetSec,
                isUnilateral = match.isUnilateral,
                fixedNote = match.fixedNote,
                ptTargetLabel = match.ptTargetLabel
            )

            val shouldUpdateRir = match.rirTarget != null && exDraft.programExercise.rirTarget != match.rirTarget
            val updatedSets = if (shouldUpdateRir) {
                exDraft.sets.map { st ->
                    if (st.completed) st
                    else st.copy(rir = match.rirTarget, prevRir = st.prevRir ?: match.rirTarget)
                }
            } else {
                exDraft.sets
            }

            exDraft.copy(
                programExercise = mergedPe,
                sets = updatedSets
            )
        }

        return draft.copy(exercises = updatedExercises)
    }

    fun hydrateMissingDraftMetadataFromMesocycle(
        draft: ActiveSessionDraft,
        scheda: Mesocycle
    ): ActiveSessionDraft {
        if (draft.ref.mesocycleId != scheda.id) return draft

        val targetWeek = draft.ref.weekNumber?.let { wn ->
            scheda.weeks.firstOrNull { it.weekNumber == wn }
        } ?: scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }
            ?: scheda.weeks.firstOrNull()
            ?: return draft

        val targetDay = draft.ref.dayId?.let { did ->
            targetWeek.days.firstOrNull { it.id == did }
        } ?: targetWeek.days.firstOrNull()
            ?: return draft

        var changed = false
        val hydratedExercises = draft.exercises.mapIndexed { idx, exDraft ->
            val match = findMatchingExercise(exDraft.programExercise, idx, targetDay.exercises)
                ?: return@mapIndexed exDraft

            val curPe = exDraft.programExercise
            val nextNote = if (curPe.fixedNote.isBlank() && match.fixedNote.isNotBlank()) {
                match.fixedNote
            } else {
                curPe.fixedNote
            }
            val nextRir = curPe.rirTarget ?: match.rirTarget

            if (nextNote != curPe.fixedNote || nextRir != curPe.rirTarget) {
                changed = true
                exDraft.copy(
                    programExercise = curPe.copy(
                        fixedNote = nextNote,
                        rirTarget = nextRir
                    )
                )
            } else {
                exDraft
            }
        }

        return if (changed) draft.copy(exercises = hydratedExercises) else draft
    }

    fun applyDraftFixedNotesToMesocycle(
        draft: ActiveSessionDraft,
        scheda: Mesocycle
    ): Mesocycle? {
        if (draft.ref.mesocycleId != scheda.id) return null

        val notesById = draft.exercises.associate { it.programExercise.id to it.programExercise.fixedNote }
        val notesByIdentity = draft.exercises.associate {
            exerciseIdentityKey(it.programExercise) to it.programExercise.fixedNote
        }

        val targetWeek = draft.ref.weekNumber?.let { wn ->
            scheda.weeks.firstOrNull { it.weekNumber == wn }
        } ?: scheda.weeks.firstOrNull { it.weekNumber == scheda.selectedWeek }
            ?: scheda.weeks.firstOrNull()
        val targetDay = draft.ref.dayId?.let { did ->
            targetWeek?.days?.firstOrNull { it.id == did }
        }
        val targetDayCode = targetDay?.dayCode

        fun updateDay(day: WorkoutDayTemplate, allowIdentityFallback: Boolean): WorkoutDayTemplate {
            val nextExercises = day.exercises.map { ex ->
                val nextNote = notesById[ex.id]
                    ?: if (allowIdentityFallback) notesByIdentity[exerciseIdentityKey(ex)] else null
                if (nextNote != null && nextNote != ex.fixedNote) {
                    ex.copy(fixedNote = nextNote)
                } else {
                    ex
                }
            }
            return if (nextExercises == day.exercises) day else day.copy(exercises = nextExercises)
        }

        val updatedTemplateDays = scheda.templateDays.map { day ->
            val allowFallback = (targetDayCode != null && day.dayCode == targetDayCode) || scheda.templateDays.size == 1
            updateDay(day, allowFallback)
        }

        val updatedWeeks = scheda.weeks.map { wk ->
            val nextDays = wk.days.map { day ->
                val allowFallback = day.id == draft.ref.dayId ||
                    (targetDayCode != null && day.dayCode == targetDayCode) ||
                    wk.days.size == 1
                updateDay(day, allowFallback)
            }
            if (nextDays == wk.days) wk else wk.copy(days = nextDays)
        }

        if (updatedTemplateDays == scheda.templateDays && updatedWeeks == scheda.weeks) {
            return null
        }

        return scheda.copy(
            templateDays = updatedTemplateDays,
            weeks = updatedWeeks
        )
    }

    private fun findMatchingExercise(
        current: ProgramExercise,
        index: Int,
        candidates: List<ProgramExercise>
    ): ProgramExercise? {
        candidates.firstOrNull { it.id == current.id }?.let { return it }
        candidates.getOrNull(index)?.takeIf { sameIdentity(it, current) }?.let { return it }
        return candidates.firstOrNull { sameIdentity(it, current) }
    }

    private fun sameIdentity(a: ProgramExercise, b: ProgramExercise): Boolean =
        (a.catalogId != null && a.catalogId == b.catalogId) ||
            a.name.equals(b.name, ignoreCase = true)

    private fun exerciseIdentityKey(ex: ProgramExercise): String =
        ex.catalogId ?: ex.name.trim().lowercase()
}
