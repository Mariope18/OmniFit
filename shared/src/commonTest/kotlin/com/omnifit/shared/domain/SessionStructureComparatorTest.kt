package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveExerciseDraft
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveSetDraft
import com.omnifit.shared.model.ActiveWorkoutKind
import com.omnifit.shared.model.ActiveWorkoutRef
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionStructureComparatorTest {

    private val bench = ProgramExercise(id = "e1", catalogId = "panca_piana", name = "Panca piana", setsCount = 3)
    private val row = ProgramExercise(id = "e2", catalogId = "rematore", name = "Rematore", setsCount = 4)
    private val squat = ProgramExercise(id = "e3", catalogId = "squat", name = "Squat", setsCount = 3)

    private val day = WorkoutDayTemplate(
        id = "w1_A_0",
        name = "Giorno 1",
        exercises = listOf(bench, row)
    )
    private val scheda = Mesocycle(
        id = "scheda_1",
        name = "Scheda Forza",
        weeks = listOf(MesocycleWeek(weekNumber = 1, days = listOf(day)))
    )
    private val ref = ActiveWorkoutRef(
        kind = ActiveWorkoutKind.MESOCYCLE,
        mesocycleId = "scheda_1",
        weekNumber = 1,
        dayId = "w1_A_0"
    )

    private fun draftWith(vararg items: Pair<ProgramExercise, Int>): ActiveSessionDraft = ActiveSessionDraft(
        ref = ref,
        title = "Scheda Forza · Giorno 1",
        source = WorkoutSource.PERSONAL,
        startedAtEpochMs = 1000L,
        structureModified = true,
        exercises = items.map { (pe, setsCount) ->
            ActiveExerciseDraft(
                programExercise = pe,
                sets = (1..setsCount).map { ActiveSetDraft(setNumber = it) }
            )
        }
    )

    @Test
    fun removingThenRestoringSetClearsStructuralDiff() {
        val base = SessionStructureComparator.resolveBaseExercises(ref, listOf(scheda))
        val unmodified = draftWith(bench to 3, row to 4)
        assertFalse(SessionStructureComparator.hasStructuralChanges(unmodified, base))

        // Remove 1 set from bench -> diff detected
        val removed = draftWith(bench to 2, row to 4)
        assertTrue(SessionStructureComparator.hasStructuralChanges(removed, base))

        // Add the set back -> matches base again, even though draft.structureModified was true!
        val restored = draftWith(bench to 3, row to 4)
        assertFalse(SessionStructureComparator.hasStructuralChanges(restored, base))
    }

    @Test
    fun addingOrRemovingExerciseDetectsStructuralDiff() {
        val base = SessionStructureComparator.resolveBaseExercises(ref, listOf(scheda))
        val addedEx = draftWith(bench to 3, row to 4, squat to 3)
        assertTrue(SessionStructureComparator.hasStructuralChanges(addedEx, base))

        val removedEx = draftWith(bench to 3)
        assertTrue(SessionStructureComparator.hasStructuralChanges(removedEx, base))
    }
}
