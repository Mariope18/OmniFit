package com.omnifit.shared.storage.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.omnifit.shared.model.ActiveProgramSelection
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile
import com.omnifit.shared.storage.OmniFitJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

const val OMNIFIT_PREFS_FILE = "omnifit_settings.preferences_pb"

fun createPreferencesDataStore(produceFilePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { produceFilePath().toPath() }
    )

class UserSettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val PROFILE_JSON = stringPreferencesKey("user_profile_json")
        val PREFERENCES_JSON = stringPreferencesKey("user_preferences_json")
        val ACTIVE_SESSION_JSON = stringPreferencesKey("active_session_draft_json")
    }

    val profileFlow: Flow<UserProfile> = dataStore.data.map { prefs ->
        decodeProfile(prefs[Keys.PROFILE_JSON])
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        decodePreferences(prefs[Keys.PREFERENCES_JSON])
    }

    val activeSessionDraftFlow: Flow<ActiveSessionDraft?> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.ACTIVE_SESSION_JSON]
        if (raw.isNullOrBlank()) null
        else runCatching { OmniFitJson.decodeFromString(ActiveSessionDraft.serializer(), raw) }.getOrNull()
    }

    suspend fun saveActiveSessionDraft(draft: ActiveSessionDraft?) {
        dataStore.edit { prefs ->
            if (draft == null) {
                prefs.remove(Keys.ACTIVE_SESSION_JSON)
            } else {
                prefs[Keys.ACTIVE_SESSION_JSON] = OmniFitJson.encodeToString(ActiveSessionDraft.serializer(), draft)
            }
        }
    }

    suspend fun getProfileOnce(): UserProfile = profileFlow.first()

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun updateProfile(transform: (UserProfile) -> UserProfile) {
        dataStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            val updated = enforceModeInvariant(transform(current))
            prefs[Keys.PROFILE_JSON] = OmniFitJson.encodeToString(UserProfile.serializer(), updated)
        }
    }

    suspend fun setActiveMode(mode: AppMode) {
        updateProfile { profile ->
            if (mode == AppMode.COACH && !profile.coachEnabled) {
                profile.copy(activeMode = AppMode.PERSONAL)
            } else {
                profile.copy(activeMode = mode)
            }
        }
    }

    suspend fun setCoachEnabled(enabled: Boolean) {
        updateProfile { profile ->
            profile.copy(
                coachEnabled = enabled,
                activeMode = if (!enabled) AppMode.PERSONAL else profile.activeMode
            )
        }
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        dataStore.edit { prefs ->
            val current = decodePreferences(prefs[Keys.PREFERENCES_JSON])
            val updated = transform(current)
            prefs[Keys.PREFERENCES_JSON] = OmniFitJson.encodeToString(UserPreferences.serializer(), updated)
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        updatePreferences { it.copy(themeMode = themeMode) }
    }

    suspend fun setEffortScale(effortScale: EffortScale) {
        updatePreferences { it.copy(effortScale = effortScale) }
    }

    suspend fun setActivePersonalProgram(selection: ActiveProgramSelection?) {
        updatePreferences { it.copy(activePersonalProgram = selection) }
    }

    suspend fun replaceAll(profile: UserProfile, preferences: UserPreferences) {
        dataStore.edit { prefs ->
            val sanitizedProfile = enforceModeInvariant(profile)
            prefs[Keys.PROFILE_JSON] = OmniFitJson.encodeToString(UserProfile.serializer(), sanitizedProfile)
            prefs[Keys.PREFERENCES_JSON] = OmniFitJson.encodeToString(UserPreferences.serializer(), preferences)
        }
    }

    private fun decodeProfile(raw: String?): UserProfile {
        val parsed = if (raw.isNullOrBlank()) {
            defaultProfile()
        } else {
            runCatching { OmniFitJson.decodeFromString(UserProfile.serializer(), raw) }
                .getOrElse { defaultProfile() }
        }
        return enforceModeInvariant(parsed)
    }

    private fun decodePreferences(raw: String?): UserPreferences {
        if (raw.isNullOrBlank()) return UserPreferences()
        return runCatching { OmniFitJson.decodeFromString(UserPreferences.serializer(), raw) }
            .getOrElse { UserPreferences() }
    }

    private fun enforceModeInvariant(profile: UserProfile): UserProfile =
        if (!profile.coachEnabled && profile.activeMode != AppMode.PERSONAL) {
            profile.copy(activeMode = AppMode.PERSONAL)
        } else {
            profile
        }

    companion object {
        fun defaultProfile(): UserProfile = UserProfile(
            uid = "local-athlete",
            displayName = "Atleta",
            coachEnabled = false,
            activeMode = AppMode.PERSONAL
        )
    }
}
