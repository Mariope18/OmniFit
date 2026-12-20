package com.omnifit.shared.domain

import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.BodyCompositionResult
import com.omnifit.shared.model.BodyMeasurementEntry
import kotlin.math.log10
import kotlin.math.round

object BodyCompositionCalculator {
    private const val MIN_BODY_FAT_PERCENT = 3.0
    private const val MAX_BODY_FAT_PERCENT = 60.0

    fun calculateUsNavy(
        heightCm: Double?,
        sex: BiologicalSex,
        entry: BodyMeasurementEntry
    ): BodyCompositionResult {
        if (heightCm == null || heightCm <= 0.0) {
            return BodyCompositionResult.Incomplete(listOf("Altezza (Profilo)"))
        }

        val rawBf: Double = when (sex) {
            BiologicalSex.FEMALE -> {
                val missing = buildList {
                    if (entry.neckCm == null || entry.neckCm <= 0.0) add("Collo")
                    if (entry.waistCm == null || entry.waistCm <= 0.0) add("Vita")
                    if (entry.hipsCm == null || entry.hipsCm <= 0.0) add("Fianchi")
                }
                if (missing.isNotEmpty()) {
                    return BodyCompositionResult.Incomplete(missing)
                }
                val sum = entry.waistCm!! + entry.hipsCm!! - entry.neckCm!!
                if (sum <= 0.0) {
                    return BodyCompositionResult.Invalid("Vita + Fianchi deve superare il Collo.")
                }
                495.0 / (1.29579 - 0.35004 * log10(sum) + 0.22100 * log10(heightCm)) - 450.0
            }

            BiologicalSex.MALE -> {
                val missing = buildList {
                    if (entry.neckCm == null || entry.neckCm <= 0.0) add("Collo")
                    if (entry.abdomenCm == null || entry.abdomenCm <= 0.0) add("Addome")
                }
                if (missing.isNotEmpty()) {
                    return BodyCompositionResult.Incomplete(missing)
                }
                val diff = entry.abdomenCm!! - entry.neckCm!!
                if (diff <= 0.0) {
                    return BodyCompositionResult.Invalid("L'addome deve essere maggiore del collo.")
                }
                495.0 / (1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(heightCm)) - 450.0
            }
        }

        val clampedBf = (round(rawBf * 10.0) / 10.0).coerceIn(MIN_BODY_FAT_PERCENT, MAX_BODY_FAT_PERCENT)
        val weightKg = entry.weightKg?.takeIf { it > 0.0 }
        val fatMassKg = weightKg?.let { round(it * (clampedBf / 100.0) * 10.0) / 10.0 }
        val leanMassKg = if (weightKg != null && fatMassKg != null) {
            round((weightKg - fatMassKg) * 10.0) / 10.0
        } else {
            null
        }

        return BodyCompositionResult.Success(
            bodyFatPercent = clampedBf,
            fatMassKg = fatMassKg,
            leanMassKg = leanMassKg
        )
    }
}
