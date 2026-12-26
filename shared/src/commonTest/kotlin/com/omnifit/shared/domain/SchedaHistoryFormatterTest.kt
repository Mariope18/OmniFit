package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.LoggedExercise
import com.omnifit.shared.model.LoggedSet
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SchedaHistoryFormatterTest {

    private val scheda = Mesocycle(
        id = "scheda_1",
        name = "Scheda 3 giorni",
        source = WorkoutSource.PERSONAL,
        templateDays = listOf(
            WorkoutDayTemplate(
                id = "day_a",
                dayCode = "A",
                name = "Forza",
                exercises = listOf(
                    ProgramExercise(id = "e1", catalogId = "rdl", name = "Stacco rumeno manubri", setsCount = 3, repsSpec = "8-10")
                )
            )
        )
    )

    private val log1 = WorkoutSessionLog(
        id = "l1",
        source = WorkoutSource.PERSONAL,
        mesocycleId = "scheda_1",
        weekNumber = 1,
        workoutDayId = "day_a",
        workoutName = "Forza",
        startedAtEpochMs = 1_000_000L,
        completedAtEpochMs = 1_003_600_000L,
        durationSec = 2700,
        sessionNote = "Ottimo focus",
        exercises = listOf(
            LoggedExercise(
                exerciseId = "e1",
                catalogId = "rdl",
                name = "Stacco rumeno manubri",
                sets = listOf(
                    LoggedSet(1, weightKg = 10.0, reps = 8, rir = 2.0, completed = true),
                    LoggedSet(2, weightKg = 10.0, reps = 8, rir = 2.0, completed = true)
                )
            )
        )
    )

    private val log2 = WorkoutSessionLog(
        id = "l2",
        source = WorkoutSource.PERSONAL,
        mesocycleId = "scheda_1",
        weekNumber = 2,
        workoutDayId = "day_a",
        workoutName = "Forza",
        startedAtEpochMs = 2_000_000L,
        completedAtEpochMs = 2_003_600_000L,
        durationSec = 3000,
        exercises = listOf(
            LoggedExercise(
                exerciseId = "e1",
                catalogId = "rdl",
                name = "Stacco rumeno manubri",
                todayNote = "Carico salito bene",
                sets = listOf(
                    LoggedSet(1, weightKg = 17.5, reps = 8, rir = 2.0, completed = true),
                    LoggedSet(2, weightKg = 17.5, reps = 8, rir = 2.0, completed = true)
                )
            )
        )
    )

    private val otherSchedaLog = log1.copy(id = "l_other", mesocycleId = "scheda_other")

    @Test
    fun filtersLogsAndComputesSummaryAndProgression() {
        val filtered = SchedaHistoryFormatter.filterLogsForScheda(scheda, listOf(log1, otherSchedaLog, log2))
        assertEquals(listOf("l2", "l1"), filtered.map { it.id })

        val summary = SchedaHistoryFormatter.summarize(filtered)
        assertEquals(2, summary.sessionsCount)
        assertEquals(4, summary.totalSetsCompleted)
        assertEquals(160.0 + 280.0, summary.totalVolumeKg)
        assertEquals(5700, summary.totalDurationSec)

        val groups = SchedaHistoryFormatter.groupByExercise(scheda, filtered)
        assertEquals(1, groups.size)
        assertEquals("Stacco rumeno manubri", groups.first().name)
        assertEquals(7.5, groups.first().deltaWeightKg)
        assertEquals("10 kg × 8·8", groups.first().entries.first().setsSummary)
        assertEquals("17,5 kg × 8·8", groups.first().entries.last().setsSummary)
    }

    @Test
    fun formatsPlainTextAndEscapedHtml() {
        val filtered = SchedaHistoryFormatter.filterLogsForScheda(scheda, listOf(log1, log2))
        val text = SchedaHistoryFormatter.formatPlainText(scheda, filtered, EffortScale.RIR) { ts ->
            if (ts == log1.completedAtEpochMs) "20 Dic" else "25 Dic"
        }
        assertTrue(text.contains("ARCHIVIO SCHEDA · Scheda 3 giorni"))
        assertTrue(text.contains("Periodo: 20 Dic → 25 Dic"))
        assertTrue(text.contains("17,5 kg × 8 · RIR 2"))
        assertTrue(text.contains("(+7,5 kg)"))

        val html = SchedaHistoryFormatter.formatPrintableHtml(
            scheda.copy(name = "Push <A&B>"),
            filtered,
            EffortScale.RPE
        ) { "25 Dic" }
        assertTrue(html.contains("Push &lt;A&amp;B&gt;"))
        assertTrue(html.contains("RPE 8"))
        assertTrue(html.contains("(+7,5 kg)"))
    }
}
