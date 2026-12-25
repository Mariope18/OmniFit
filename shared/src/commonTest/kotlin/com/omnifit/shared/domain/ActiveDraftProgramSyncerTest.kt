package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveExerciseDraft
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveSetDraft
import com.omnifit.shared.model.ActiveWorkoutKind
import com.omnifit.shared.model.ActiveWorkoutRef
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ActiveDraftProgramSyncerTest {

    private fun buildScheda(
        rir: Double?,
        fixedNote: String,
        setsCount: Int = 3
    ): Mesocycle {
        val day1 = WorkoutDayTemplate(
            id = "tpl_1",
            name = "Upper A",
            dayCode = "A",
            exercises = listOf(
                ProgramExercise(
                    id = "ex_bench",
                    catalogId = "panca_manubri",
                    name = "Panca piana manubri",
                    setsCount = setsCount,
                    repsSpec = "8-10",
                    restSec = 120,
                    rirTarget = rir,
                    fixedNote = fixedNote
                )
            )
        )
        val day2 = WorkoutDayTemplate(
            id = "tpl_2",
            name = "Lower B",
            dayCode = "B",
            exercises = listOf(
                ProgramExercise(
                    id = "ex_squat",
                    catalogId = "squat",
                    name = "Squat",
                    setsCount = 4,
                    repsSpec = "6",
                    restSec = 180,
                    rirTarget = 2.0,
                    fixedNote = "Scendi sotto il parallelo"
                )
            )
        )
        val weeks = MesocycleGenerator.generateWeeks(
            durationWeeks = 4,
            templateDays = listOf(day1, day2),
            deloadLastWeek = false,
            source = WorkoutSource.PERSONAL
        )
        return Mesocycle(
            id = "meso_1",
            name = "Forza",
            source = WorkoutSource.PERSONAL,
            weeks = weeks,
            templateDays = listOf(day1, day2),
            selectedWeek = 1,
            hasWeeks = true
        )
    }

    @Test
    fun syncDraftWithMesocycleRebuildsUntouchedDraft() {
        val originalScheda = buildScheda(rir = null, fixedNote = "", setsCount = 3)
        val week1DayA = originalScheda.weeks[0].days[0]
        val draft = ActiveSessionDraft(
            ref = ActiveWorkoutRef(
                kind = ActiveWorkoutKind.MESOCYCLE,
                mesocycleId = originalScheda.id,
                weekNumber = 1,
                dayId = week1DayA.id
            ),
            title = "Forza · S1 · Upper A",
            source = WorkoutSource.PERSONAL,
            startedAtEpochMs = 1000L,
            exercises = listOf(
                ActiveExerciseDraft(
                    programExercise = week1DayA.exercises[0],
                    sets = listOf(
                        ActiveSetDraft(setNumber = 1, rir = 2.0),
                        ActiveSetDraft(setNumber = 2, rir = 2.0),
                        ActiveSetDraft(setNumber = 3, rir = 2.0)
                    )
                )
            )
        )

        val editedScheda = buildScheda(rir = 1.5, fixedNote = "Fermo 1s al petto", setsCount = 4)
        val synced = ActiveDraftProgramSyncer.syncDraftWithMesocycle(draft, editedScheda, emptyList())

        assertEquals(1, synced.exercises.size)
        assertEquals(1.5, synced.exercises[0].programExercise.rirTarget)
        assertEquals("Fermo 1s al petto", synced.exercises[0].programExercise.fixedNote)
        assertEquals(4, synced.exercises[0].sets.size)
        assertEquals(1.5, synced.exercises[0].sets[0].rir)
    }

    @Test
    fun syncDraftWithMesocyclePreservesCompletedSetsWhenInProgress() {
        val originalScheda = buildScheda(rir = 2.0, fixedNote = "", setsCount = 3)
        val week1DayA = originalScheda.weeks[0].days[0]
        val draft = ActiveSessionDraft(
            ref = ActiveWorkoutRef(
                kind = ActiveWorkoutKind.MESOCYCLE,
                mesocycleId = originalScheda.id,
                weekNumber = 1,
                dayId = week1DayA.id
            ),
            title = "Forza · S1 · Upper A",
            source = WorkoutSource.PERSONAL,
            startedAtEpochMs = 1000L,
            timerRunningSinceEpochMs = 1000L,
            exercises = listOf(
                ActiveExerciseDraft(
                    programExercise = week1DayA.exercises[0],
                    todayNote = "Spalla ok",
                    sets = listOf(
                        ActiveSetDraft(setNumber = 1, weightKg = 24.0, reps = 10, rir = 2.0, completed = true),
                        ActiveSetDraft(setNumber = 2, rir = 2.0, completed = false),
                        ActiveSetDraft(setNumber = 3, rir = 2.0, completed = false)
                    )
                )
            )
        )

        val editedScheda = buildScheda(rir = 1.0, fixedNote = "Scapole addotte", setsCount = 4)
        val synced = ActiveDraftProgramSyncer.syncDraftWithMesocycle(draft, editedScheda, emptyList())

        val syncedEx = synced.exercises[0]
        assertEquals("Scapole addotte", syncedEx.programExercise.fixedNote)
        assertEquals(1.0, syncedEx.programExercise.rirTarget)
        assertEquals("Spalla ok", syncedEx.todayNote)
        assertEquals(3, syncedEx.sets.size)
        // Completed set keeps its logged RIR; uncompleted sets pick up new target RIR
        assertEquals(2.0, syncedEx.sets[0].rir)
        assertEquals(24.0, syncedEx.sets[0].weightKg)
        assertEquals(1.0, syncedEx.sets[1].rir)
        assertEquals(1.0, syncedEx.sets[2].rir)
    }

    @Test
    fun hydrateMissingDraftMetadataOnlyFillsBlankNoteAndNullRir() {
        val scheda = buildScheda(rir = 1.5, fixedNote = "Fermo 1s", setsCount = 3)
        val week1DayA = scheda.weeks[0].days[0]
        val staleDraft = ActiveSessionDraft(
            ref = ActiveWorkoutRef(
                kind = ActiveWorkoutKind.MESOCYCLE,
                mesocycleId = scheda.id,
                weekNumber = 1,
                dayId = week1DayA.id
            ),
            title = "Forza · S1 · Upper A",
            source = WorkoutSource.PERSONAL,
            startedAtEpochMs = 1000L,
            exercises = listOf(
                ActiveExerciseDraft(
                    programExercise = week1DayA.exercises[0].copy(rirTarget = null, fixedNote = ""),
                    sets = listOf(ActiveSetDraft(setNumber = 1, rir = 2.0))
                )
            )
        )

        val hydrated = ActiveDraftProgramSyncer.hydrateMissingDraftMetadataFromMesocycle(staleDraft, scheda)
        assertEquals("Fermo 1s", hydrated.exercises[0].programExercise.fixedNote)
        assertEquals(1.5, hydrated.exercises[0].programExercise.rirTarget)

        // Does NOT overwrite existing non-blank note or non-null rir
        val customDraft = staleDraft.copy(
            exercises = listOf(
                staleDraft.exercises[0].copy(
                    programExercise = week1DayA.exercises[0].copy(rirTarget = 3.0, fixedNote = "Nota locale")
                )
            )
        )
        val untouched = ActiveDraftProgramSyncer.hydrateMissingDraftMetadataFromMesocycle(customDraft, scheda)
        assertEquals("Nota locale", untouched.exercises[0].programExercise.fixedNote)
        assertEquals(3.0, untouched.exercises[0].programExercise.rirTarget)
    }

    @Test
    fun applyDraftFixedNotesPersistsBackToTemplateAndAllWeeksOfThatDay() {
        val scheda = buildScheda(rir = 2.0, fixedNote = "", setsCount = 3)
        val week1DayA = scheda.weeks[0].days[0]
        val draft = ActiveSessionDraft(
            ref = ActiveWorkoutRef(
                kind = ActiveWorkoutKind.MESOCYCLE,
                mesocycleId = scheda.id,
                weekNumber = 1,
                dayId = week1DayA.id
            ),
            title = "Forza · S1 · Upper A",
            source = WorkoutSource.PERSONAL,
            startedAtEpochMs = 1000L,
            exercises = listOf(
                ActiveExerciseDraft(
                    programExercise = week1DayA.exercises[0].copy(fixedNote = "Panca inclinata 15 gradi"),
                    sets = listOf(ActiveSetDraft(setNumber = 1, rir = 2.0))
                )
            )
        )

        val updated = ActiveDraftProgramSyncer.applyDraftFixedNotesToMesocycle(draft, scheda)
        assertNotNull(updated)
        assertEquals("Panca inclinata 15 gradi", updated.templateDays[0].exercises[0].fixedNote)
        updated.weeks.forEach { wk ->
            assertEquals("Panca inclinata 15 gradi", wk.days[0].exercises[0].fixedNote)
            // Other day's note stays untouched
            assertEquals("Scendi sotto il parallelo", wk.days[1].exercises[0].fixedNote)
        }

        // Calling again with identical notes returns null (no-op)
        assertNull(ActiveDraftProgramSyncer.applyDraftFixedNotesToMesocycle(draft, updated))
    }
}
