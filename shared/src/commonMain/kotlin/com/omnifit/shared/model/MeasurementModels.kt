package com.omnifit.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class OptionalMeasureType(val label: String, val unit: String = "cm") {
    WAIST_CM("Vita"),
    HIPS_CM("Fianchi"),
    CHEST_CM("Petto"),
    SHOULDERS_CM("Spalle"),
    ARM_RIGHT_CM("Braccio Dx"),
    ARM_LEFT_CM("Braccio Sx"),
    THIGH_RIGHT_CM("Coscia Dx"),
    THIGH_LEFT_CM("Coscia Sx"),
    CALF_RIGHT_CM("Polpaccio Dx"),
    CALF_LEFT_CM("Polpaccio Sx"),
    ANKLE_DORSIFLEXION_RIGHT_CM("Dorsiflessione Caviglia Dx"),
    ANKLE_DORSIFLEXION_LEFT_CM("Dorsiflessione Caviglia Sx")
}

@Serializable
data class BodyMeasurementEntry(
    val id: String,
    val recordedAtEpochMs: Long,
    val weightKg: Double? = null,
    val neckCm: Double? = null,
    val abdomenCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val optionalValues: Map<OptionalMeasureType, Double> = emptyMap(),
    val note: String = ""
)

sealed interface BodyCompositionResult {
    data class Success(
        val bodyFatPercent: Double,
        val fatMassKg: Double?,
        val leanMassKg: Double?
    ) : BodyCompositionResult

    data class Incomplete(
        val missingFields: List<String>
    ) : BodyCompositionResult

    data class Invalid(
        val message: String
    ) : BodyCompositionResult
}
