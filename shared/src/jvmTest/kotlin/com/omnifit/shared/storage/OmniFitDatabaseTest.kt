package com.omnifit.shared.storage

import com.omnifit.shared.model.BodyMeasurementEntry
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.DefaultCatalog
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.LoggedExercise
import com.omnifit.shared.model.LoggedSet
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.OptionalMeasureType
import com.omnifit.shared.model.ProgramExercise
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OmniFitDatabaseTest {
    @Test
    fun seedsDefaultCatalogAndManagesCustomExercises() = runTest {
        val dir = Files.createTempDirectory("omnifit_db_catalog")
        val db = createInMemoryJvmDatabase()
        try {
            val prefs = UserSettingsRepository(createJvmPreferencesDataStore(dir.resolve("prefs.preferences_pb").toString()))
            val repo = OmniFitLocalRepository(db, prefs)

            repo.ensureDefaultCatalogSeeded()
            assertEquals(DefaultCatalog.exercises.size, repo.catalogFlow.first().size)

            val custom = CatalogExercise(
                id = "custom_landmine_press",
                name = "Landmine Press",
                muscleGroup = MuscleGroup.SPINTA,
                equipment = EquipmentType.BILANCIERE,
                isUnilateral = true,
                isCustom = true,
                aliases = listOf("landmine")
            )
            repo.upsertCatalogExercise(custom)
            assertEquals(DefaultCatalog.exercises.size + 1, repo.catalogFlow.first().size)

            // Deleting a default exercise must be ignored (only isCustom = 1 deleted)
            repo.deleteCustomExercise("panca_manubri")
            assertEquals(DefaultCatalog.exercises.size + 1, repo.catalogFlow.first().size)

            repo.deleteCustomExercise(custom.id)
            assertEquals(DefaultCatalog.exercises.size, repo.catalogFlow.first().size)
        } finally {
            db.close()
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun persistsAndRoundTripsFullBackupSnapshot() = runTest {
        val dir1 = Files.createTempDirectory("omnifit_db_src")
        val dir2 = Files.createTempDirectory("omnifit_db_dst")
        val db1 = createInMemoryJvmDatabase()
        val db2 = createInMemoryJvmDatabase()
        try {
            val prefs1 = UserSettingsRepository(createJvmPreferencesDataStore(dir1.resolve("p1.preferences_pb").toString()))
            val repo1 = OmniFitLocalRepository(db1, prefs1)
            repo1.ensureDefaultCatalogSeeded()

            prefs1.updateProfile { it.copy(displayName = "Mario", heightCm = 175.0) }
            prefs1.setThemeMode(ThemeMode.MATERIAL3_DARK)
            prefs1.setEffortScale(EffortScale.RPE)

            val template = WorkoutDayTemplate(
                id = "tpl_upper",
                name = "Upper A",
                source = WorkoutSource.PERSONAL,
                exercises = listOf(
                    ProgramExercise(
                        id = "ex_1",
                        catalogId = "panca_manubri",
                        name = "Panca piana manubri",
                        setsCount = 4,
                        repsSpec = "8-10",
                        rirTarget = 2.0
                    )
                )
            )
            repo1.upsertTemplate(template, updatedAtEpochMs = 1000L)

            val mesocycle = Mesocycle(
                id = "meso_1",
                name = "Forza Base",
                source = WorkoutSource.PERSONAL,
                isActive = true,
                createdAtEpochMs = 2000L,
                weeks = listOf(MesocycleWeek(weekNumber = 1, days = listOf(template)))
            )
            repo1.upsertMesocycle(mesocycle)

            val log = WorkoutSessionLog(
                id = "log_1",
                source = WorkoutSource.PERSONAL,
                mesocycleId = "meso_1",
                weekNumber = 1,
                workoutDayId = "tpl_upper",
                workoutName = "Upper A",
                startedAtEpochMs = 3000L,
                completedAtEpochMs = 6600L,
                durationSec = 3600,
                sessionNote = "Ottima spinta",
                exercises = listOf(
                    LoggedExercise(
                        exerciseId = "ex_1",
                        catalogId = "panca_manubri",
                        name = "Panca piana manubri",
                        todayNote = "Spalla ok",
                        sets = listOf(LoggedSet(setNumber = 1, weightKg = 18.0, reps = 8, rir = 2.0, completed = true))
                    )
                )
            )
            repo1.upsertLog(log)

            val measurement = BodyMeasurementEntry(
                id = "meas_1",
                recordedAtEpochMs = 7000L,
                weightKg = 75.0,
                neckCm = 38.0,
                abdomenCm = 86.0,
                optionalValues = mapOf(OptionalMeasureType.THIGH_RIGHT_CM to 56.0)
            )
            repo1.upsertMeasurement(measurement)

            val backupJson = repo1.exportBackupJson()

            val prefs2 = UserSettingsRepository(createJvmPreferencesDataStore(dir2.resolve("p2.preferences_pb").toString()))
            val repo2 = OmniFitLocalRepository(db2, prefs2)
            repo2.importBackupJson(backupJson)

            assertEquals("Mario", prefs2.getProfileOnce().displayName)
            assertEquals(ThemeMode.MATERIAL3_DARK, prefs2.getPreferencesOnce().themeMode)
            assertEquals(EffortScale.RPE, prefs2.getPreferencesOnce().effortScale)
            assertEquals(listOf(template), repo2.observeTemplates(WorkoutSource.PERSONAL).first())
            assertTrue(repo2.observeTemplates(WorkoutSource.COACH).first().isEmpty())
            assertEquals(listOf(mesocycle), repo2.observeMesocycles(WorkoutSource.PERSONAL).first())
            assertEquals(listOf(log), repo2.logsFlow.first())
            assertEquals(listOf(measurement), repo2.measurementsFlow.first())
        } finally {
            db1.close()
            db2.close()
            dir1.toFile().deleteRecursively()
            dir2.toFile().deleteRecursively()
        }
    }
}
