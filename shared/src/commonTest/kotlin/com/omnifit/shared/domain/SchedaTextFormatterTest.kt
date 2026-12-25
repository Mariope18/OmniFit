package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SchedaTextFormatterTest {

    @Test
    fun formatsMultiWeekSchedaInRirAndRpeIncludingDeloadAndSupersets() {
        val day1 = WorkoutDayTemplate(
            id = "d1",
            name = "Upper A",
            dayCode = "A",
            warmupNote = "5' vogatore + mobilità spalle",
            exercises = listOf(
                ProgramExercise(
                    id = "ex1",
                    name = "Panca piana",
                    setsCount = 4,
                    repsSpec = "6-8",
                    restSec = 120,
                    rirTarget = 2.0,
                    tempo = "3-1-1-0",
                    fixedNote = "Fermo al petto 1s",
                    supersetWithNext = true
                ),
                ProgramExercise(
                    id = "ex2",
                    name = "Rematore manubrio",
                    setsCount = 4,
                    repsSpec = "10",
                    restSec = 90,
                    rirTarget = 1.5
                )
            )
        )
        val day2 = WorkoutDayTemplate(
            id = "d2",
            name = "Lower B",
            dayCode = "B",
            exercises = listOf(
                ProgramExercise(
                    id = "ex3",
                    name = "Squat",
                    setsCount = 4,
                    repsSpec = "5",
                    restSec = 180,
                    rirTarget = 2.0
                )
            )
        )
        val weeks = MesocycleGenerator.generateWeeks(
            durationWeeks = 4,
            templateDays = listOf(day1, day2),
            deloadLastWeek = true,
            source = WorkoutSource.PERSONAL
        )
        val meso = Mesocycle(
            id = "m1",
            name = "Forza Ipertrofia",
            source = WorkoutSource.PERSONAL,
            weeks = weeks,
            deloadLastWeek = true,
            templateDays = listOf(day1, day2),
            selectedWeek = 1,
            hasWeeks = true
        )

        val rirText = SchedaTextFormatter.formatSchedaText(meso, weekNumber = 1, effortScale = EffortScale.RIR)
        assertTrue(rirText.startsWith("Forza Ipertrofia — Settimana 1\n\n"))
        assertContains(rirText, "[Upper A]")
        assertContains(rirText, "Riscaldamento: 5' vogatore + mobilità spalle")
        assertContains(rirText, "Panca piana 4x6-8 RIR 2 3-1-1-0 rec 2' - Fermo al petto 1s")
        assertContains(rirText, "+ Rematore manubrio 4x10 RIR 1.5 rec 90s")
        assertContains(rirText, "[Lower B]")
        assertContains(rirText, "Squat 4x5 RIR 2 rec 3'")

        val rpeText = SchedaTextFormatter.formatSchedaText(meso, weekNumber = 1, effortScale = EffortScale.RPE)
        assertContains(rpeText, "Panca piana 4x6-8 RPE 8 3-1-1-0 rec 2' - Fermo al petto 1s")
        assertContains(rpeText, "+ Rematore manubrio 4x10 RPE 8.5 rec 90s")

        val deloadText = SchedaTextFormatter.formatSchedaText(meso, weekNumber = 4, effortScale = EffortScale.RIR)
        assertTrue(deloadText.startsWith("Forza Ipertrofia — Settimana 4 (Scarico)\n\n"))
        assertContains(deloadText, "Panca piana 3x6-8")
        assertContains(deloadText, "Squat 3x5")
    }

    @Test
    fun formatsFreeSchedaWithoutWeekHeaderAndHandlesEmptyDay() {
        val day1 = WorkoutDayTemplate(
            id = "f1",
            name = "Giorno 1",
            dayCode = "A",
            exercises = listOf(
                ProgramExercise(
                    id = "ex1",
                    name = "Plank",
                    setsCount = 3,
                    repsSpec = "45s",
                    restSec = 60,
                    isBodyweight = true,
                    isTimed = true,
                    targetSec = 45
                )
            )
        )
        val day2 = WorkoutDayTemplate(
            id = "f2",
            name = "Giorno 2",
            dayCode = "B",
            exercises = emptyList()
        )
        val freeScheda = Mesocycle(
            id = "free_1",
            name = "Full Body Casa",
            source = WorkoutSource.PERSONAL,
            weeks = MesocycleGenerator.generateFreeWeek(listOf(day1, day2)),
            templateDays = listOf(day1, day2),
            selectedWeek = 1,
            hasWeeks = false
        )

        val text = SchedaTextFormatter.formatSchedaText(freeScheda, effortScale = EffortScale.RIR)
        assertTrue(text.startsWith("Full Body Casa — Scheda libera\n\n"))
        assertFalse(text.contains("Settimana 1"))
        assertContains(text, "[Giorno 1]")
        assertContains(text, "Plank 3x45s BW rec 1'")
        assertContains(text, "[Giorno 2]\n(Nessun esercizio)")
    }
}
