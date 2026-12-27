package com.omnifit.shared.domain

import com.omnifit.shared.model.LoggedExercise
import com.omnifit.shared.model.LoggedSet
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExerciseHistoryResolverTest {
    private val log1 = WorkoutSessionLog(
        id = "l1",
        source = WorkoutSource.COACH,
        mesocycleId = "m1",
        weekNumber = 1,
        workoutDayId = "d1",
        workoutName = "Seduta A",
        startedAtEpochMs = 1000L,
        completedAtEpochMs = 2000L,
        durationSec = 2400,
        exercises = listOf(
            LoggedExercise(
                exerciseId = "ex_coach",
                catalogId = "panca_manubri",
                name = "Panca piana manubri",
                todayNote = "Ottimo controllo",
                sets = listOf(
                    LoggedSet(setNumber = 1, weightKg = 16.0, reps = 8, rir = 2.0, completed = true),
                    LoggedSet(setNumber = 2, weightKg = 16.0, reps = 8, rir = 2.0, completed = true)
                )
            )
        )
    )

    private val log2 = WorkoutSessionLog(
        id = "l2",
        source = WorkoutSource.PERSONAL,
        mesocycleId = "m2",
        weekNumber = 2,
        workoutDayId = "d2",
        workoutName = "Upper A",
        startedAtEpochMs = 5000L,
        completedAtEpochMs = 6000L,
        durationSec = 2700,
        exercises = listOf(
            LoggedExercise(
                exerciseId = "ex_pers",
                catalogId = "panca_manubri",
                name = "Panca manubri",
                todayNote = "Di fretta oggi",
                sets = listOf(
                    LoggedSet(setNumber = 1, weightKg = 18.0, reps = 8, rir = 2.0, completed = true),
                    LoggedSet(setNumber = 2, weightKg = 18.0, reps = 7, rir = 1.0, completed = true)
                )
            )
        )
    )

    @Test
    fun buildsChronologicalDiaryAndFiltersByMesocycle() {
        val all = ExerciseHistoryResolver.diaryForExercise("panca_manubri", "Panca piana manubri", listOf(log2, log1))
        assertEquals(2, all.size)
        assertEquals("l1", all[0].logId)
        assertEquals("8·8", all[0].repsSummary)
        assertEquals(16.0, all[0].maxWeightKg)
        assertEquals("l2", all[1].logId)
        assertEquals("8·7", all[1].repsSummary)
        assertEquals("Di fretta oggi", all[1].todayNote)

        val cycleOnly = ExerciseHistoryResolver.diaryForExercise("panca_manubri", "Panca piana manubri", listOf(log2, log1), mesocycleIdFilter = "m2")
        assertEquals(1, cycleOnly.size)
        assertEquals("l2", cycleOnly[0].logId)
    }

    @Test
    fun resolvesPreviousSessionPlaceholdersAndFallbackHint() {
        val program = ProgramExercise(id = "p", catalogId = "panca_manubri", name = "Panca piana manubri", setsCount = 3)
        val hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(program, listOf(log1, log2))
        assertEquals(3, hints.size)
        assertEquals(18.0, hints[0].weightKg)
        assertEquals(8, hints[0].reps)
        assertEquals(2.0, hints[0].rir)
        assertEquals(18.0, hints[1].weightKg)
        assertEquals(7, hints[1].reps)
        assertEquals(1.0, hints[1].rir)
        // Extra set falls back to last completed set
        assertEquals(18.0, hints[2].weightKg)
        assertEquals(7, hints[2].reps)

        // First time ever without hint -> nulls
        val fresh = ProgramExercise(id = "f", catalogId = "squat_bilanciere", name = "Squat bilanciere", setsCount = 2)
        val freshHints = ExerciseHistoryResolver.previousPlaceholdersForExercise(fresh, listOf(log1, log2))
        assertNull(freshHints[0].weightKg)
        assertNull(freshHints[0].reps)
        assertNull(freshHints[0].rir)

        // First time ever with Keep pasted weight hint -> only weight hint populated
        val withHint = ProgramExercise(id = "h", catalogId = "squat_bilanciere", name = "Squat bilanciere", setsCount = 2, previousWeightHintKg = 60.0, rirTarget = 2.0)
        val hintOnly = ExerciseHistoryResolver.previousPlaceholdersForExercise(withHint, emptyList())
        assertEquals(60.0, hintOnly[0].weightKg)
        assertNull(hintOnly[0].reps)
        assertEquals(2.0, hintOnly[0].rir)
    }

    @Test
    fun filtersDiaryByWorkoutDayIdWhenRequested() {
        val dayOnly = ExerciseHistoryResolver.diaryForExercise(
            catalogId = "panca_manubri",
            name = "Panca piana manubri",
            logs = listOf(log2, log1),
            workoutDayIdFilter = "d1"
        )
        assertEquals(1, dayOnly.size)
        assertEquals("l1", dayOnly[0].logId)
    }

    @Test
    fun filtersDiaryAndPlaceholdersBySameDaySlotAcrossWeeks() {
        val w1Day1 = log1.copy(id = "w1_d1", mesocycleId = "m_multi", weekNumber = 1, workoutDayId = "w1_A_0", completedAtEpochMs = 1000L)
        val w1Day2 = log2.copy(id = "w1_d2", mesocycleId = "m_multi", weekNumber = 1, workoutDayId = "w1_B_1", completedAtEpochMs = 2000L)
        val w2Day2 = log2.copy(id = "w2_d2", mesocycleId = "m_multi", weekNumber = 2, workoutDayId = "w2_B_1", completedAtEpochMs = 3000L)
        val allLogs = listOf(w1Day1, w1Day2, w2Day2)

        // When opening Week 2 Day 2 (w2_B_1), only Day 2 logs (w1_B_1, w2_B_1) appear — never Day 1 (w1_A_0)
        val day2Diary = ExerciseHistoryResolver.diaryForExercise(
            catalogId = "panca_manubri",
            name = "Panca manubri",
            logs = allLogs,
            mesocycleIdFilter = "m_multi",
            workoutDayIdFilter = "w2_B_1"
        )
        assertEquals(listOf("w1_d2", "w2_d2"), day2Diary.map { it.logId })

        // When opening Day 1 (w2_A_0), only Day 1 logs (w1_A_0) appear and placeholders use Day 1's 16 kg
        val program = ProgramExercise(id = "p", catalogId = "panca_manubri", name = "Panca manubri", setsCount = 2)
        val day1Hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(
            exercise = program,
            logs = allLogs,
            mesocycleIdFilter = "m_multi",
            workoutDayIdFilter = "w2_A_0"
        )
        assertEquals(16.0, day1Hints[0].weightKg)

        // First time on Day 3 (w1_C_2) -> no cross-day bleed from Day 1 or Day 2
        val day3Hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(
            exercise = program,
            logs = allLogs,
            mesocycleIdFilter = "m_multi",
            workoutDayIdFilter = "w1_C_2"
        )
        assertNull(day3Hints[0].weightKg)
        assertNull(day3Hints[0].reps)
    }

    @Test
    fun unifiesOneRmSeriesAcrossCoachAndPersonalLogs() {
        val points = ExerciseHistoryResolver.oneRmSeriesForExercise("panca_manubri", listOf(log2, log1))
        assertEquals(2, points.size)
        assertEquals(WorkoutSource.COACH, points[0].source)
        assertEquals(WorkoutSource.PERSONAL, points[1].source)
        assertEquals(24.0, points[1].estimate.roundedKg)
    }
}
