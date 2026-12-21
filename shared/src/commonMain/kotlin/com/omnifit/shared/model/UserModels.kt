package com.omnifit.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppMode {
    PERSONAL,
    COACH
}

@Serializable
enum class ThemeMode {
    DARK_SPORT,
    MATERIAL3_LIGHT,
    MATERIAL3_DARK
}

@Serializable
enum class EffortScale {
    RIR,
    RPE
}

@Serializable
enum class BiologicalSex {
    MALE,
    FEMALE
}

@Serializable
data class UserProfile(
    val uid: String,
    val displayName: String,
    val avatarUri: String? = null,
    val heightCm: Double? = null,
    val sex: BiologicalSex = BiologicalSex.MALE,
    val age: Int? = null,
    val equipmentNotes: String = "",
    val clinicalNotes: String = "",
    val coachEnabled: Boolean = false,
    val activeMode: AppMode = AppMode.PERSONAL
)

@Serializable
enum class ActiveProgramKind {
    MESOCYCLE,
    SINGLE
}

@Serializable
data class ActiveProgramSelection(
    val kind: ActiveProgramKind,
    val id: String
)

@Serializable
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK_SPORT,
    val effortScale: EffortScale = EffortScale.RIR,
    val timerSoundEnabled: Boolean = true,
    val timerVibrationEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val diaryAlwaysOpen: Boolean = false,
    val autoSyncCalendar: Boolean = false,
    val tracked1RmExerciseIds: List<String> = emptyList(),
    val visibleOptionalMeasures: List<OptionalMeasureType> = OptionalMeasureType.entries,
    val activePersonalProgram: ActiveProgramSelection? = null
)
