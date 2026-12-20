package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import kotlin.test.Test
import kotlin.test.assertEquals

class EffortScaleConverterTest {
    @Test
    fun roundTripConversionsAreExact() {
        assertEquals(10.0, EffortScaleConverter.rirToRpe(0.0))
        assertEquals(8.0, EffortScaleConverter.rirToRpe(2.0))
        assertEquals(8.5, EffortScaleConverter.rirToRpe(1.5))

        assertEquals(0.0, EffortScaleConverter.rpeToRir(10.0))
        assertEquals(2.0, EffortScaleConverter.rpeToRir(8.0))
        assertEquals(1.5, EffortScaleConverter.rpeToRir(8.5))

        assertEquals(2.0, EffortScaleConverter.rpeToRir(EffortScaleConverter.rirToRpe(2.0)))
        assertEquals(7.5, EffortScaleConverter.rirToRpe(EffortScaleConverter.rpeToRir(7.5)))
    }

    @Test
    fun clampingStaysWithinZeroToTen() {
        assertEquals(10.0, EffortScaleConverter.rirToRpe(-2.0))
        assertEquals(0.0, EffortScaleConverter.rirToRpe(12.0))
        assertEquals(0.0, EffortScaleConverter.rpeToRir(11.0))
        assertEquals(10.0, EffortScaleConverter.rpeToRir(-1.0))
    }

    @Test
    fun displayAndStorageHelpersRespectScale() {
        assertEquals(2.0, EffortScaleConverter.toDisplayValue(2.0, EffortScale.RIR))
        assertEquals(8.0, EffortScaleConverter.toDisplayValue(2.0, EffortScale.RPE))
        assertEquals(2.0, EffortScaleConverter.fromDisplayValue(8.0, EffortScale.RPE))
        assertEquals(1.5, EffortScaleConverter.fromDisplayValue(1.5, EffortScale.RIR))
    }

    @Test
    fun presetsAndFormattingMatchSpec() {
        assertEquals(listOf(0.0, 1.0, 2.0, 3.0), EffortScaleConverter.quickPresets(EffortScale.RIR))
        assertEquals(listOf(7.0, 8.0, 9.0, 10.0), EffortScaleConverter.quickPresets(EffortScale.RPE))
        assertEquals("2", EffortScaleConverter.formatEffortNumber(2.0))
        assertEquals("1.5", EffortScaleConverter.formatEffortNumber(1.5))
        assertEquals("8.5", EffortScaleConverter.formatEffortNumber(8.50))
    }
}
