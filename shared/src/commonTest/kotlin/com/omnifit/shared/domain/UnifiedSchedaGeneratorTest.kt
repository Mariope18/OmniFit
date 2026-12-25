package com.omnifit.shared.domain

import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.OmniFitJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnifiedSchedaGeneratorTest {

    private val bench = ProgramExercise(id = "ex_1", name = "Panca piana", setsCount = 4, repsSpec = "6-8")
    private val row = ProgramExercise(id = "ex_2", name = "Rematore", setsCount = 3, repsSpec = "8-10")
    private val squat = ProgramExercise(id = "ex_3", name = "Squat", setsCount = 4, repsSpec = "5")

    @Test
    fun resizeTemplateDaysPreservesCustomNamesAndExercises() {
        val initial = listOf(
            WorkoutDayTemplate(id = "d1", name = "Spinta", dayCode = "A", exercises = listOf(bench)),
            WorkoutDayTemplate(id = "d2", name = "Tirata", dayCode = "B", exercises = listOf(row))
        )

        val grown = MesocycleGenerator.resizeTemplateDays(initial, 4)
        assertEquals(4, grown.size)
        assertEquals("Spinta", grown[0].name)
        assertEquals(listOf(bench), grown[0].exercises)
        assertEquals("Tirata", grown[1].name)
        assertEquals("Giorno 3", grown[2].name)
        assertEquals("C", grown[2].dayCode)
        assertEquals("Giorno 4", grown[3].name)
        assertEquals("D", grown[3].dayCode)

        val shrunk = MesocycleGenerator.resizeTemplateDays(grown, 2)
        assertEquals(2, shrunk.size)
        assertEquals("Spinta", shrunk[0].name)
        assertEquals("Tirata", shrunk[1].name)
    }

    @Test
    fun generateFreeWeekKeepsExactSetsWithoutDeload() {
        val days = listOf(
            WorkoutDayTemplate(id = "d1", name = "  Full Body Casa  ", dayCode = "A", exercises = listOf(bench, squat)),
            WorkoutDayTemplate(id = "d2", name = "", dayCode = "B", exercises = listOf(row))
        )

        val weeks = MesocycleGenerator.generateFreeWeek(days)
        assertEquals(1, weeks.size)
        assertFalse(weeks[0].isDeload)
        assertEquals(1, weeks[0].weekNumber)
        assertEquals("Full Body Casa", weeks[0].days[0].name)
        assertEquals(4, weeks[0].days[0].exercises[0].setsCount)
        assertEquals("Giorno 2", weeks[0].days[1].name)
    }

    @Test
    fun reconcileAndDetectPreservesPerWeekCustomizationsAndPropagatesRenames() {
        val templateDays = listOf(
            WorkoutDayTemplate(id = "d1", name = "Spinta", dayCode = "A", exercises = listOf(bench)),
            WorkoutDayTemplate(id = "d2", name = "Tirata", dayCode = "B", exercises = listOf(row))
        )
        val initialWeeks = MesocycleGenerator.generateWeeks(
            durationWeeks = 4,
            templateDays = templateDays,
            deloadLastWeek = true
        )
        // Customize Week 2, Day 0 (add Squat and bump Bench to 5 sets)
        val customizedWeeks = initialWeeks.map { wk ->
            if (wk.weekNumber != 2) wk
            else wk.copy(
                days = wk.days.mapIndexed { idx, d ->
                    if (idx == 0) d.copy(exercises = listOf(bench.copy(setsCount = 5), squat))
                    else d
                }
            )
        }
        val meso = Mesocycle(
            id = "m_1",
            name = "Forza",
            source = WorkoutSource.PERSONAL,
            weeks = customizedWeeks,
            deloadLastWeek = true,
            templateDays = templateDays,
            hasWeeks = true
        )

        val detectedKeys = MesocycleGenerator.detectCustomizedWeekDayKeys(meso)
        assertEquals(setOf(MesocycleGenerator.weekDayKey(2, 0)), detectedKeys)

        // Rename Day 0 from "Spinta" -> "Petto & Spalle" and update Day 1 base exercises
        val updatedTemplates = listOf(
            templateDays[0].copy(name = "Petto & Spalle"),
            templateDays[1].copy(exercises = listOf(row.copy(setsCount = 4)))
        )
        val reconciled = MesocycleGenerator.reconcileWeeks(
            existingWeeks = customizedWeeks,
            customizedKeys = detectedKeys,
            durationWeeks = 4,
            templateDays = updatedTemplates,
            deloadLastWeek = true
        )

        val wk2Day0 = reconciled[1].days[0]
        assertEquals("Petto & Spalle", wk2Day0.name)
        assertEquals(2, wk2Day0.exercises.size)
        assertEquals(5, wk2Day0.exercises[0].setsCount)

        // Uncustomized day 1 in week 2 should reflect updated base sets (4)
        val wk2Day1 = reconciled[1].days[1]
        assertEquals(4, wk2Day1.exercises[0].setsCount)

        // Week 4 deload still applies -1 set on uncustomized days (4 -> 3)
        assertTrue(reconciled[3].isDeload)
        assertEquals(3, reconciled[3].days[0].exercises[0].setsCount)
        assertEquals(3, reconciled[3].days[1].exercises[0].setsCount)
    }

    @Test
    fun legacyMesocycleJsonDefaultsHasWeeksToTrue() {
        val legacyJson = """
            {
              "id": "meso_old",
              "name": "Vecchio Mesociclo",
              "source": "PERSONAL",
              "weeks": [],
              "isActive": true,
              "createdAtEpochMs": 1000,
              "splitName": "A-B-A",
              "deloadLastWeek": true,
              "templateDays": [],
              "selectedWeek": 1
            }
        """.trimIndent()
        val decoded = OmniFitJson.decodeFromString(Mesocycle.serializer(), legacyJson)
        assertTrue(decoded.hasWeeks)
    }
}
