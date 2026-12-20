package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeepWorkoutParserTest {
    @Test
    fun parsesStandardRangeRestRirTempoAndNote() {
        val parsed = KeepWorkoutParser.parseKeepText(
            "Panca manubri 4x8-10 RIR 2 3-1-1-0 rec 1'30 - fermo al petto"
        )
        assertEquals(1, parsed.size)
        val ex = parsed[0]
        assertEquals("panca_manubri", ex.catalogId)
        assertEquals("Panca piana manubri", ex.name)
        assertEquals(4, ex.setsCount)
        assertEquals("8-10", ex.repsSpec)
        assertEquals(2.0, ex.rirTarget)
        assertEquals("3-1-1-0", ex.tempo)
        assertEquals(90, ex.restSec)
        assertEquals("fermo al petto", ex.note)
        assertNull(ex.previousWeightHintKg)
    }

    @Test
    fun convertsRpeInputToCanonicalRir() {
        val parsed = KeepWorkoutParser.parseKeepText("Panca manubri 3x8 RPE 8 rec 2'")
        val ex = parsed[0]
        assertEquals(2.0, ex.rirTarget)
        assertEquals(120, ex.restSec)
    }

    @Test
    fun parsesPyramidAndSerializesWithoutNxPrefix() {
        val parsed = KeepWorkoutParser.parseKeepText("Curl manubri 12/10/8 rec 60s")
        val ex = parsed[0]
        assertEquals("curl_manubri", ex.catalogId)
        assertEquals(3, ex.setsCount)
        assertEquals("12/10/8", ex.repsSpec)
        assertEquals(60, ex.restSec)

        val serialized = KeepWorkoutParser.serializeToKeepText(listOf(ex.toProgramExercise("e1")))
        assertEquals("Curl bicipiti manubri 12/10/8 rec 1'", serialized)
        assertFalse(serialized.contains("3x12/10/8"))
    }

    @Test
    fun parsesTimedAndMaxBodyweightExercises() {
        val parsed = KeepWorkoutParser.parseKeepText(
            """
            Plank 3x45s rec 60s - bacino neutro
            Trazioni 3xMAX BW rec 2'
            """.trimIndent()
        )
        assertEquals(2, parsed.size)

        val plank = parsed[0]
        assertEquals("plank", plank.catalogId)
        assertTrue(plank.isTimed)
        assertTrue(plank.isBodyweight)
        assertEquals(45, plank.targetSec)
        assertEquals("45s", plank.repsSpec)
        assertEquals("bacino neutro", plank.note)

        val trazioni = parsed[1]
        assertEquals("trazioni", trazioni.catalogId)
        assertTrue(trazioni.isBodyweight)
        assertEquals("MAX", trazioni.repsSpec)
        assertEquals(120, trazioni.restSec)
    }

    @Test
    fun parsesInlineAndMultilineSupersets() {
        val inline = KeepWorkoutParser.parseKeepText("SS: Panca manubri 3x10 + Rematore manubrio 3x10 rec 90s")
        assertEquals(2, inline.size)
        assertTrue(inline[0].supersetWithNext)
        assertFalse(inline[1].supersetWithNext)

        val multi = KeepWorkoutParser.parseKeepText(
            """
            Alzate laterali 3x12 rec 45s
            + Curl manubri 3x12 rec 60s
            """.trimIndent()
        )
        assertEquals(2, multi.size)
        assertTrue(multi[0].supersetWithNext)
        assertFalse(multi[1].supersetWithNext)
    }

    @Test
    fun capturesOldWeightStrictlyAsPreviousHintAndOmitsOnSerialization() {
        val parsed = KeepWorkoutParser.parseKeepText("Panca manubri 4x8 18,5kg RIR 1.5 rec 2'")
        val ex = parsed[0]
        assertEquals(18.5, ex.previousWeightHintKg)
        assertEquals(1.5, ex.rirTarget)

        val serialized = KeepWorkoutParser.serializeToKeepText(listOf(ex.toProgramExercise("e1")))
        assertFalse(serialized.contains("18"))
        assertFalse(serialized.contains("kg"))
    }

    @Test
    fun losslessRoundTripForBothRirAndRpe() {
        val original = """
            Panca piana manubri 4x8-10 RIR 2 3-1-1-0 rec 2' - fermo al petto
            + Rematore con manubrio 3x10 RIR 1.5 rec 1'30
            Curl bicipiti manubri 12/10/8 rec 1'
            Plank isometrico 3x45s BW rec 1'
            Trazioni alla sbarra 3xMAX BW rec 2'
        """.trimIndent()

        val firstPass = KeepWorkoutParser.parseKeepText(original)
        val programs = firstPass.mapIndexed { i, p -> p.toProgramExercise("ex_$i") }

        listOf(EffortScale.RIR, EffortScale.RPE).forEach { scale ->
            val serialized = KeepWorkoutParser.serializeToKeepText(programs, scale)
            val secondPass = KeepWorkoutParser.parseKeepText(serialized)
            assertEquals(firstPass.size, secondPass.size, "Size mismatch for scale $scale")

            firstPass.zip(secondPass).forEach { (a, b) ->
                assertEquals(a.catalogId, b.catalogId)
                assertEquals(a.name, b.name)
                assertEquals(a.setsCount, b.setsCount)
                assertEquals(a.repsSpec, b.repsSpec)
                assertEquals(a.restSec, b.restSec)
                assertEquals(a.rirTarget, b.rirTarget)
                assertEquals(a.tempo, b.tempo)
                assertEquals(a.isBodyweight, b.isBodyweight)
                assertEquals(a.isTimed, b.isTimed)
                assertEquals(a.targetSec, b.targetSec)
                assertEquals(a.supersetWithNext, b.supersetWithNext)
                assertEquals(a.note, b.note)
            }
        }
    }
}
