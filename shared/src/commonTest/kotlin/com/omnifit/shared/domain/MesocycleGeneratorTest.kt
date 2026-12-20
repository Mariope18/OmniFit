package com.omnifit.shared.domain

import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MesocycleGeneratorTest {
    @Test
    fun generatesExpectedSplitPresetDays() {
        assertEquals(listOf("A", "B"), MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.ABA).map { it.dayCode })
        assertEquals(listOf("A", "B", "C", "D"), MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.UPPER_LOWER).map { it.dayCode })
        assertEquals(listOf("A", "B", "C"), MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.PPL).map { it.dayCode })
        assertEquals(1, MesocycleGenerator.defaultTemplateDaysForSplit(SplitPreset.CUSTOM).size)
    }

    @Test
    fun appliesDeloadMinusOneSetOnlyOnFinalWeekWithFloorOfOne() {
        val template = WorkoutDayTemplate(
            id = "tpl_a",
            name = "Seduta A",
            dayCode = "A",
            exercises = listOf(
                ProgramExercise(id = "e1", name = "Panca piana manubri", setsCount = 4, supersetWithNext = true),
                ProgramExercise(id = "e2", name = "Plank", setsCount = 1, isTimed = true, targetSec = 45, supersetWithNext = true)
            )
        )

        val weeks = MesocycleGenerator.generateWeeks(
            durationWeeks = 4,
            templateDays = listOf(template),
            deloadLastWeek = true
        )

        assertEquals(4, weeks.size)
        assertFalse(weeks[0].isDeload)
        assertEquals(4, weeks[0].days[0].exercises[0].setsCount)
        assertTrue(weeks[0].days[0].exercises[0].supersetWithNext)
        // Last exercise cannot stay linked as supersetWithNext
        assertFalse(weeks[0].days[0].exercises[1].supersetWithNext)

        assertTrue(weeks[3].isDeload)
        assertEquals(3, weeks[3].days[0].exercises[0].setsCount)
        assertEquals(1, weeks[3].days[0].exercises[1].setsCount)
    }

    @Test
    fun disablesDeloadWhenSingleWeekMesocycle() {
        val template = WorkoutDayTemplate(id = "t", name = "A", dayCode = "A", exercises = listOf(ProgramExercise("e", name = "Squat", setsCount = 4)))
        val weeks = MesocycleGenerator.generateWeeks(durationWeeks = 1, templateDays = listOf(template), deloadLastWeek = true)
        assertFalse(weeks[0].isDeload)
        assertEquals(4, weeks[0].days[0].exercises[0].setsCount)
    }
}
