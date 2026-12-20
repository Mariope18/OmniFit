package com.omnifit.shared.domain

import com.omnifit.shared.model.BiologicalSex
import com.omnifit.shared.model.BodyCompositionResult
import com.omnifit.shared.model.BodyMeasurementEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class BodyCompositionCalculatorTest {
    @Test
    fun calculatesMaleUsNavyWithFatAndLeanMass() {
        val entry = BodyMeasurementEntry(
            id = "m1",
            recordedAtEpochMs = 1L,
            weightKg = 75.0,
            neckCm = 38.0,
            abdomenCm = 86.0
        )
        val result = BodyCompositionCalculator.calculateUsNavy(
            heightCm = 175.0,
            sex = BiologicalSex.MALE,
            entry = entry
        )
        val success = assertIs<BodyCompositionResult.Success>(result)
        // 495 / (1.0324 - 0.19077 * log10(48) + 0.15456 * log10(175)) - 450 = 17.7076 -> 17.7%
        assertEquals(17.7, success.bodyFatPercent)
        assertEquals(13.3, success.fatMassKg)
        assertEquals(61.7, success.leanMassKg)
    }

    @Test
    fun calculatesFemaleUsNavy() {
        val entry = BodyMeasurementEntry(
            id = "f1",
            recordedAtEpochMs = 1L,
            weightKg = 60.0,
            neckCm = 32.0,
            waistCm = 70.0,
            hipsCm = 95.0
        )
        val result = BodyCompositionCalculator.calculateUsNavy(
            heightCm = 165.0,
            sex = BiologicalSex.FEMALE,
            entry = entry
        )
        val success = assertIs<BodyCompositionResult.Success>(result)
        // 495 / (1.29579 - 0.35004 * log10(133) + 0.22100 * log10(165)) - 450 = 24.8562 -> 24.9%
        assertEquals(24.9, success.bodyFatPercent)
        assertEquals(14.9, success.fatMassKg)
        assertEquals(45.1, success.leanMassKg)
    }

    @Test
    fun returnsNullMassesWhenWeightOmitted() {
        val entry = BodyMeasurementEntry(
            id = "m2",
            recordedAtEpochMs = 1L,
            weightKg = null,
            neckCm = 38.0,
            abdomenCm = 86.0
        )
        val success = assertIs<BodyCompositionResult.Success>(
            BodyCompositionCalculator.calculateUsNavy(175.0, BiologicalSex.MALE, entry)
        )
        assertEquals(17.7, success.bodyFatPercent)
        assertNull(success.fatMassKg)
        assertNull(success.leanMassKg)
    }

    @Test
    fun handlesIncompleteAndInvalidInputs() {
        val base = BodyMeasurementEntry(id = "x", recordedAtEpochMs = 1L)

        val missingHeight = assertIs<BodyCompositionResult.Incomplete>(
            BodyCompositionCalculator.calculateUsNavy(null, BiologicalSex.MALE, base)
        )
        assertEquals(listOf("Altezza (Profilo)"), missingHeight.missingFields)

        val missingMale = assertIs<BodyCompositionResult.Incomplete>(
            BodyCompositionCalculator.calculateUsNavy(175.0, BiologicalSex.MALE, base)
        )
        assertEquals(listOf("Collo", "Addome"), missingMale.missingFields)

        val invalidMale = BodyCompositionCalculator.calculateUsNavy(
            heightCm = 175.0,
            sex = BiologicalSex.MALE,
            entry = base.copy(neckCm = 40.0, abdomenCm = 39.0)
        )
        assertIs<BodyCompositionResult.Invalid>(invalidMale)

        val invalidFemale = BodyCompositionCalculator.calculateUsNavy(
            heightCm = 165.0,
            sex = BiologicalSex.FEMALE,
            entry = base.copy(neckCm = 40.0, waistCm = 20.0, hipsCm = 18.0)
        )
        assertIs<BodyCompositionResult.Invalid>(invalidFemale)
    }

    @Test
    fun clampsExtremeBodyFatToRange() {
        val ultraLow = assertIs<BodyCompositionResult.Success>(
            BodyCompositionCalculator.calculateUsNavy(
                heightCm = 190.0,
                sex = BiologicalSex.MALE,
                entry = BodyMeasurementEntry(id = "l", recordedAtEpochMs = 1L, neckCm = 42.0, abdomenCm = 50.0)
            )
        )
        assertEquals(3.0, ultraLow.bodyFatPercent)

        val ultraHigh = assertIs<BodyCompositionResult.Success>(
            BodyCompositionCalculator.calculateUsNavy(
                heightCm = 150.0,
                sex = BiologicalSex.MALE,
                entry = BodyMeasurementEntry(id = "h", recordedAtEpochMs = 1L, neckCm = 30.0, abdomenCm = 160.0)
            )
        )
        assertEquals(60.0, ultraHigh.bodyFatPercent)
    }
}
