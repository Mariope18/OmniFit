package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import kotlin.math.round

object EffortScaleConverter {
    private const val MAX_EFFORT = 10.0

    fun rirToRpe(rir: Double): Double = (MAX_EFFORT - rir).coerceIn(0.0, MAX_EFFORT)

    fun rpeToRir(rpe: Double): Double = (MAX_EFFORT - rpe).coerceIn(0.0, MAX_EFFORT)

    fun toDisplayValue(canonicalRir: Double, scale: EffortScale): Double =
        when (scale) {
            EffortScale.RIR -> canonicalRir.coerceIn(0.0, MAX_EFFORT)
            EffortScale.RPE -> rirToRpe(canonicalRir)
        }

    fun fromDisplayValue(displayValue: Double, scale: EffortScale): Double =
        when (scale) {
            EffortScale.RIR -> displayValue.coerceIn(0.0, MAX_EFFORT)
            EffortScale.RPE -> rpeToRir(displayValue)
        }

    fun quickPresets(scale: EffortScale): List<Double> =
        when (scale) {
            EffortScale.RIR -> listOf(0.0, 1.0, 2.0, 3.0)
            EffortScale.RPE -> listOf(7.0, 8.0, 9.0, 10.0)
        }

    fun formatEffortNumber(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        val asLong = rounded.toLong()
        if (rounded == asLong.toDouble()) {
            return asLong.toString()
        }
        val text = rounded.toString()
        return text.trimEnd('0').trimEnd('.')
    }
}
