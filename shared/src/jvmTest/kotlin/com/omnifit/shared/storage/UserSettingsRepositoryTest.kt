package com.omnifit.shared.storage

import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserSettingsRepositoryTest {
    @Test
    fun defaultsToPersonalModeWithCoachDisabledAndDarkSportRir() = runTest {
        val dir = Files.createTempDirectory("omnifit_prefs_defaults")
        try {
            val file = dir.resolve("settings.preferences_pb").toString()
            val repo = UserSettingsRepository(createJvmPreferencesDataStore(file))

            val profile = repo.getProfileOnce()
            assertFalse(profile.coachEnabled)
            assertEquals(AppMode.PERSONAL, profile.activeMode)

            val prefs = repo.getPreferencesOnce()
            assertEquals(ThemeMode.DARK_SPORT, prefs.themeMode)
            assertEquals(EffortScale.RIR, prefs.effortScale)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun enforcesCoachEnabledInvariant() = runTest {
        val dir = Files.createTempDirectory("omnifit_prefs_guard")
        try {
            val file = dir.resolve("settings.preferences_pb").toString()
            val repo = UserSettingsRepository(createJvmPreferencesDataStore(file))

            // Blocked when coachEnabled == false
            repo.setActiveMode(AppMode.COACH)
            assertEquals(AppMode.PERSONAL, repo.getProfileOnce().activeMode)

            // Allowed when coachEnabled == true
            repo.setCoachEnabled(true)
            repo.setActiveMode(AppMode.COACH)
            assertTrue(repo.getProfileOnce().coachEnabled)
            assertEquals(AppMode.COACH, repo.getProfileOnce().activeMode)

            // Disabling coachEnabled forces mode back to PERSONAL
            repo.setCoachEnabled(false)
            assertFalse(repo.getProfileOnce().coachEnabled)
            assertEquals(AppMode.PERSONAL, repo.getProfileOnce().activeMode)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun persistsThemeEffortScaleAndProfileAcrossInstances() = runTest {
        val dir = Files.createTempDirectory("omnifit_prefs_persist")
        try {
            val file = dir.resolve("settings.preferences_pb").toString()
            val ds = createJvmPreferencesDataStore(file)
            val repo = UserSettingsRepository(ds)

            repo.updateProfile {
                it.copy(
                    displayName = "Mario",
                    heightCm = 175.0,
                    sex = BiologicalSex.MALE,
                    age = 31,
                    equipmentNotes = "Manubri 20kg + step",
                    clinicalNotes = "Ricostruzione LCA dx"
                )
            }
            repo.setThemeMode(ThemeMode.MATERIAL3_LIGHT)
            repo.setEffortScale(EffortScale.RPE)

            // Re-wrap same DataStore backing file in a fresh repository instance
            val readerRepo = UserSettingsRepository(ds)
            val profile = readerRepo.getProfileOnce()
            val prefs = readerRepo.getPreferencesOnce()

            assertEquals("Mario", profile.displayName)
            assertEquals(175.0, profile.heightCm)
            assertEquals(BiologicalSex.MALE, profile.sex)
            assertEquals(31, profile.age)
            assertEquals("Manubri 20kg + step", profile.equipmentNotes)
            assertEquals("Ricostruzione LCA dx", profile.clinicalNotes)
            assertEquals(ThemeMode.MATERIAL3_LIGHT, prefs.themeMode)
            assertEquals(EffortScale.RPE, prefs.effortScale)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
