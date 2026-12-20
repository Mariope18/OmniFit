package com.omnifit.shared.domain

import com.omnifit.shared.model.LoggedSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OneRmCalculatorTest {
    @Test
    fun calculatesEpleyWithRirAndHalfKgRounding() {
        // 18 * (1 + (8 + 2)/30) = 18 * 1.3333... = 24.0
        val bench = OneRmCalculator.calculateEpleyRir(weightKg = 18.0, reps = 8, rir = 2.0)
        assertNotNull(bench)
        assertEquals(24.0, bench.roundedKg)
        assertEquals(2.0, bench.effectiveRir)

        // 10 * (1 + (8 + 2)/30) = 13.333... -> rounded to 0.5 kg = 13.5
        val bulgarian = OneRmCalculator.calculateEpleyRir(weightKg = 10.0, reps = 8, rir = 2.0)
        assertNotNull(bulgarian)
        assertEquals(13.5, bulgarian.roundedKg)
    }

    @Test
    fun returnsNullForInvalidOrNonWeightedExercises() {
        assertNull(OneRmCalculator.calculateEpleyRir(weightKg = 0.0, reps = 10, rir = 1.0))
        assertNull(OneRmCalculator.calculateEpleyRir(weightKg = 20.0, reps = 0, rir = 1.0))
        assertNull(OneRmCalculator.calculateEpleyRir(weightKg = 20.0, reps = 10, rir = 1.0, isBodyweight = true))
        assertNull(OneRmCalculator.calculateEpleyRir(weightKg = 20.0, reps = 45, rir = 1.0, isTimed = true))
    }

    @Test
    fun calculatesFromRpeEquivalentToRir() {
        val fromRpe = OneRmCalculator.calculateFromRpe(weightKg = 18.0, reps = 8, rpe = 8.0)
        val fromRir = OneRmCalculator.calculateEpleyRir(weightKg = 18.0, reps = 8, rir = 2.0)
        assertEquals(fromRir, fromRpe)
    }

    @Test
    fun picksBestEstimateAmongCompletedSetsOnly() {
        val sets = listOf(
            LoggedSet(setNumber = 1, weightKg = 16.0, reps = 8, rir = 2.0, completed = true),
            LoggedSet(setNumber = 2, weightKg = 18.0, reps = 8, rir = 2.0, completed = true),
            // Higher load but NOT completed -> ignored
            LoggedSet(setNumber = 3, weightKg = 30.0, reps = 10, rir = 0.0, completed = false)
        )
        val best = OneRmCalculator.bestEstimateForSets(sets)
        assertNotNull(best)
        assertEquals(24.0, best.roundedKg)
        assertEquals(18.0, best.weightKg)
    }
}
