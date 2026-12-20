package com.omnifit.shared.domain

import com.omnifit.shared.model.LoggedSet
import kotlin.math.round

data class OneRmEstimate(
    val rawKg: Double,
    val roundedKg: Double,
    val weightKg: Double,
    val reps: Int,
    val effectiveRir: Double
)

object OneRmCalculator {
    fun calculateEpleyRir(
        weightKg: Double,
        reps: Int,
        rir: Double? = null,
        isBodyweight: Boolean = false,
        isTimed: Boolean = false
    ): OneRmEstimate? {
        if (isBodyweight || isTimed || weightKg <= 0.0 || reps <= 0) {
            return null
        }
        val effectiveRir = (rir ?: 0.0).coerceAtLeast(0.0)
        val rawKg = weightKg * (1.0 + (reps + effectiveRir) / 30.0)
        val roundedKg = round(rawKg * 2.0) / 2.0
        return OneRmEstimate(
            rawKg = rawKg,
            roundedKg = roundedKg,
            weightKg = weightKg,
            reps = reps,
            effectiveRir = effectiveRir
        )
    }

    fun calculateFromRpe(
        weightKg: Double,
        reps: Int,
        rpe: Double? = null,
        isBodyweight: Boolean = false,
        isTimed: Boolean = false
    ): OneRmEstimate? {
        val canonicalRir = rpe?.let { EffortScaleConverter.rpeToRir(it) }
        return calculateEpleyRir(
            weightKg = weightKg,
            reps = reps,
            rir = canonicalRir,
            isBodyweight = isBodyweight,
            isTimed = isTimed
        )
    }

    fun bestEstimateForSets(
        sets: List<LoggedSet>,
        isBodyweight: Boolean = false,
        isTimed: Boolean = false
    ): OneRmEstimate? {
        if (isBodyweight || isTimed) return null
        return sets
            .asSequence()
            .filter { it.completed }
            .mapNotNull { set ->
                val weight = set.weightKg ?: return@mapNotNull null
                val reps = set.reps ?: return@mapNotNull null
                calculateEpleyRir(
                    weightKg = weight,
                    reps = reps,
                    rir = set.rir,
                    isBodyweight = isBodyweight,
                    isTimed = isTimed
                )
            }
            .maxWithOrNull(compareBy<OneRmEstimate> { it.roundedKg }.thenBy { it.rawKg })
    }
}
