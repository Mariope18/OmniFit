package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveProgramKind
import com.omnifit.shared.model.ActiveProgramSelection
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.OmniFitJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ActiveProgramResolverTest {

    private val dayA = WorkoutDayTemplate(id = "d_a", name = "Seduta A · Spinta")
    private val dayB = WorkoutDayTemplate(id = "d_b", name = "Seduta B · Tirata")
    private val dayC = WorkoutDayTemplate(id = "d_c", name = "Seduta C · Gambe")

    private val meso1 = Mesocycle(
        id = "m_1",
        name = "Ipertrofia Casa",
        source = WorkoutSource.PERSONAL,
        selectedWeek = 2,
        weeks = listOf(
            MesocycleWeek(weekNumber = 1, days = listOf(dayA, dayB)),
            MesocycleWeek(weekNumber = 2, days = listOf(dayA, dayB, dayC))
        )
    )

    private val single1 = WorkoutDayTemplate(
        id = "s_1",
        name = "Full Body Express"
    )

    @Test
    fun resolvesActiveSingleWorkout() {
        val resolved = ActiveProgramResolver.resolve(
            selection = ActiveProgramSelection(ActiveProgramKind.SINGLE, "s_1"),
            mesocycles = listOf(meso1),
            templates = listOf(single1)
        )
        val single = assertIs<ResolvedActiveProgram.ActiveSingle>(resolved)
        assertEquals("Full Body Express", single.template.name)
    }

    @Test
    fun resolvesActiveMesocycleAndDefaultsToFirstDayWithoutLogs() {
        val resolved = ActiveProgramResolver.resolve(
            selection = ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, "m_1"),
            mesocycles = listOf(meso1),
            templates = listOf(single1),
            logs = emptyList()
        )
        val activeMeso = assertIs<ResolvedActiveProgram.ActiveMesocycle>(resolved)
        assertEquals(2, activeMeso.currentWeek?.weekNumber)
        assertEquals("d_a", activeMeso.nextSuggestedDay?.id)
    }

    @Test
    fun rotatesNextSuggestedDayFromLatestMesocycleLog() {
        val logA = WorkoutSessionLog(
            id = "log_1",
            source = WorkoutSource.PERSONAL,
            mesocycleId = "m_1",
            weekNumber = 2,
            workoutDayId = "d_a",
            workoutName = "Ipertrofia Casa · S2 · Seduta A · Spinta",
            startedAtEpochMs = 1000L,
            completedAtEpochMs = 2000L,
            durationSec = 1800
        )
        val afterA = assertIs<ResolvedActiveProgram.ActiveMesocycle>(
            ActiveProgramResolver.resolve(
                selection = ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, "m_1"),
                mesocycles = listOf(meso1),
                templates = emptyList(),
                logs = listOf(logA)
            )
        )
        assertEquals("d_b", afterA.nextSuggestedDay?.id)

        val logC = logA.copy(
            id = "log_2",
            workoutDayId = "d_c",
            workoutName = "Ipertrofia Casa · S2 · Seduta C · Gambe",
            completedAtEpochMs = 5000L
        )
        val afterC = assertIs<ResolvedActiveProgram.ActiveMesocycle>(
            ActiveProgramResolver.resolve(
                selection = ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, "m_1"),
                mesocycles = listOf(meso1),
                templates = emptyList(),
                logs = listOf(logA, logC)
            )
        )
        // Wraps around from C back to A
        assertEquals("d_a", afterC.nextSuggestedDay?.id)
    }

    @Test
    fun returnsNullWhenReferencedProgramWasDeleted() {
        assertNull(
            ActiveProgramResolver.resolve(
                selection = ActiveProgramSelection(ActiveProgramKind.SINGLE, "deleted_id"),
                mesocycles = listOf(meso1),
                templates = listOf(single1)
            )
        )
        assertNull(
            ActiveProgramResolver.resolve(
                selection = ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, "missing_meso"),
                mesocycles = listOf(meso1),
                templates = listOf(single1)
            )
        )
        assertNull(
            ActiveProgramResolver.resolve(
                selection = null,
                mesocycles = listOf(meso1),
                templates = listOf(single1)
            )
        )
    }

    @Test
    fun decodesLegacyUserPreferencesJsonWithoutActiveProgram() {
        val legacyJson = """
            {
              "themeMode": "DARK_SPORT",
              "effortScale": "RIR",
              "timerSoundEnabled": true,
              "timerVibrationEnabled": true,
              "keepScreenAwake": true,
              "diaryAlwaysOpen": false,
              "autoSyncCalendar": false,
              "tracked1RmExerciseIds": ["panca_piana"]
            }
        """.trimIndent()
        val decoded = OmniFitJson.decodeFromString(UserPreferences.serializer(), legacyJson)
        assertNull(decoded.activePersonalProgram)
        assertEquals(listOf("panca_piana"), decoded.tracked1RmExerciseIds)
    }
}
