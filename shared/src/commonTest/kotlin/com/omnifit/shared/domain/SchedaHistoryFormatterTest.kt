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

    @Test
    fun deduplicatesWeekInSessionTitleAndFormatsBwDeltaAndZeroDelta() {
        val multiScheda = Mesocycle(
            id = "s_prova",
            name = "Prova 1",
            source = WorkoutSource.PERSONAL,
            templateDays = listOf(
                WorkoutDayTemplate(id = "d1", dayCode = "A", name = "Giorno 1"),
                WorkoutDayTemplate(id = "d2", dayCode = "B", name = "Giorno 2")
            )
        )
        val s1Day1 = WorkoutSessionLog(
            id = "a1",
            source = WorkoutSource.PERSONAL,
            mesocycleId = "s_prova",
            weekNumber = 1,
            workoutDayId = "w1_A_0",
            workoutName = "Prova 1 · S1 · Giorno 1",
            startedAtEpochMs = 1_000L,
            completedAtEpochMs = 2_000L,
            durationSec = 1800,
            exercises = listOf(
                LoggedExercise(
                    exerciseId = "bw1",
                    catalogId = "trazioni",
                    name = "Trazioni",
                    isBodyweight = true,
                    sets = listOf(
                        LoggedSet(1, reps = 8, completed = true),
                        LoggedSet(2, reps = 8, completed = true),
                        LoggedSet(3, reps = 8, completed = true)
                    )
                ),
                LoggedExercise(
                    exerciseId = "w1",
                    catalogId = "panca",
                    name = "Panca",
                    sets = listOf(LoggedSet(1, weightKg = 60.0, reps = 8, completed = true))
                )
            )
        )
        val s1Day2 = WorkoutSessionLog(
            id = "a2",
            source = WorkoutSource.PERSONAL,
            mesocycleId = "s_prova",
            weekNumber = 1,
            workoutDayId = "w1_B_1",
            workoutName = "Prova 1 · S1 · Giorno 2",
            startedAtEpochMs = 3_000L,
            completedAtEpochMs = 4_000L,
            durationSec = 1800,
            exercises = listOf(
                LoggedExercise(
                    exerciseId = "bw2",
                    catalogId = "trazioni",
                    name = "Trazioni",
                    isBodyweight = true,
                    sets = listOf(
                        LoggedSet(1, reps = 9, completed = true),
                        LoggedSet(2, reps = 9, completed = true),
                        LoggedSet(3, reps = 9, completed = true)
                    )
                ),
                LoggedExercise(
                    exerciseId = "w2",
                    catalogId = "panca",
                    name = "Panca",
                    sets = listOf(LoggedSet(1, weightKg = 60.0, reps = 8, completed = true))
                )
            )
        )

        // Session title has no duplicate week
        assertEquals("S1 · Giorno 2", SchedaHistoryFormatter.formatSessionTitle(multiScheda, s1Day2))

        val groups = SchedaHistoryFormatter.groupByExercise(multiScheda, listOf(s1Day1, s1Day2))
        val trazioni = groups.first { it.name == "Trazioni" }
        assertEquals(null, trazioni.deltaWeightKg)
        assertEquals(3, trazioni.deltaReps)
        assertEquals(listOf("G1", "G2"), trazioni.entries.map { it.dayLabel })

        // Zero weight delta is hidden (null)
        val panca = groups.first { it.name == "Panca" }
        assertEquals(null, panca.deltaWeightKg)
        assertEquals(null, panca.deltaReps)
    }

    @Test
    fun formatsMixedBodyweightAndWeightedSetsWithinSameSession() {
        val mixedLog = WorkoutSessionLog(
            id = "mix1",
            source = WorkoutSource.PERSONAL,
            mesocycleId = "scheda_1",
            weekNumber = 1,
            workoutDayId = "day_a",
            workoutName = "Forza",
            startedAtEpochMs = 1_000L,
            completedAtEpochMs = 2_000L,
            durationSec = 1800,
            exercises = listOf(
                LoggedExercise(
                    exerciseId = "tr1",
                    catalogId = "trazioni",
                    name = "Trazioni alla sbarra presa prona",
                    isBodyweight = true,
                    sets = listOf(
                        LoggedSet(1, weightKg = null, reps = 10, completed = true),
                        LoggedSet(2, weightKg = 10.0, reps = 8, completed = true)
                    )
                ),
                LoggedExercise(
                    exerciseId = "gs1",
                    catalogId = "goblet_squat",
                    name = "Goblet Squat",
                    isBodyweight = false,
                    sets = listOf(
                        LoggedSet(1, weightKg = null, reps = 12, completed = true),
                        LoggedSet(2, weightKg = 16.0, reps = 10, completed = true)
                    )
                )
            )
        )

        val groups = SchedaHistoryFormatter.groupByExercise(scheda, listOf(mixedLog))
        val trazioni = groups.first { it.name.startsWith("Trazioni") }
        assertEquals("BW × 10 | BW +10 kg × 8", trazioni.entries.first().setsSummary)
        assertEquals(10.0, trazioni.entries.first().maxWeightKg)

        val goblet = groups.first { it.name == "Goblet Squat" }
        assertEquals("BW × 12 | 16 kg × 10", goblet.entries.first().setsSummary)
        assertEquals(16.0, goblet.entries.first().maxWeightKg)
    }
}
