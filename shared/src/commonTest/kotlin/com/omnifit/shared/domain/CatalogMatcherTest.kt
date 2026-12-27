package com.omnifit.shared.domain

import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.DefaultCatalog
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup
import com.omnifit.shared.storage.OmniFitJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogMatcherTest {
    @Test
    fun matchesCommonItalianAliasesAndDiacritics() {
        val catalog = DefaultCatalog.exercises
        assertEquals("panca_manubri", CatalogMatcher.match("Panca manubri", catalog)?.id)
        assertEquals("rematore_manubrio", CatalogMatcher.match("Rematore con manubrio", catalog)?.id)
        assertEquals("rematore_manubrio", CatalogMatcher.match("Rematore manubrio", catalog)?.id)
        assertEquals("plank", CatalogMatcher.match("Plank", catalog)?.id)
        assertEquals("squat_bulgaro", CatalogMatcher.match("Squat Bulgaro", catalog)?.id)
        assertEquals("rdl_manubri", CatalogMatcher.match("Stacco rùmeno manubri", catalog)?.id)
    }

    @Test
    fun returnsNullForUnrecognizedCustomExercise() {
        val matched = CatalogMatcher.match("Zottman Zercher Isometrico Extra", DefaultCatalog.exercises)
        assertNull(matched)
    }

    @Test
    fun normalizesDiacriticsAndStopwords() {
        assertEquals("panca manubri", CatalogMatcher.normalizeText("Pànca con manubri!"))
        assertEquals("curl bicipiti", CatalogMatcher.normalizeText("Curl dei bicipiti"))
    }

    @Test
    fun catalogHasUniqueIdsAndPreservesLegacyIds() {
        val catalog = DefaultCatalog.exercises
        assertEquals(161, catalog.size)
        assertEquals(catalog.size, catalog.map { it.id }.toSet().size)

        val legacyIds = listOf(
            "panca_manubri", "panca_inclinata_manubri", "panca_piana_bilanciere",
            "croci_manubri", "military_manubri", "alzate_laterali", "french_press_manubri",
            "push_up", "rematore_manubrio", "trazioni", "lat_machine", "pulley_basso",
            "curl_manubri", "hammer_curl", "squat_bulgaro", "squat_bilanciere",
            "goblet_squat", "affondi_indietro_manubri", "rdl_manubri", "stacco_bilanciere",
            "hip_thrust", "leg_press", "leg_extension", "leg_curl", "calf_raise_rialzo",
            "plank", "side_plank", "dead_bug"
        )
        val ids = catalog.map { it.id }.toSet()
        legacyIds.forEach { legacyId ->
            assertTrue(legacyId in ids, "Missing legacy catalogId: $legacyId")
        }
    }

    @Test
    fun filtersByMuscleGroupSubGroupEquipmentAndAliases() {
        val catalog = DefaultCatalog.exercises

        val smithResults = CatalogMatcher.filterCatalog(catalog, query = "smith machine", muscleGroup = MuscleGroup.PETTO)
        assertTrue(smithResults.any { it.id == "panca_piana_multipower" })

        val rowMachine = CatalogMatcher.filterCatalog(catalog, query = "row machine")
        assertTrue(rowMachine.any { it.id == "vertical_row" })

        val pulleyMono = CatalogMatcher.filterCatalog(catalog, query = "pulley mono")
        assertTrue(pulleyMono.any { it.id == "pulley_singolo" })

        val bStance = CatalogMatcher.filterCatalog(
            catalog,
            query = "b-stance",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.BILANCIERE
        )
        assertEquals(listOf("rdl_split_stance_bilanciere"), bStance.map { it.id })

        val bicepsDb = CatalogMatcher.filterCatalog(
            catalog,
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI
        )
        assertTrue(bicepsDb.any { it.id == "curl_manubri" })
        assertTrue(bicepsDb.none { it.subGroup == MuscleSubGroup.TRICIPITI })
    }

    @Test
    fun deserializesLegacyMuscleGroupNamesSafely() {
        val legacyJson = """{"id":"cx1","name":"Custom","muscleGroup":"SPINTA","equipment":"MANUBRI"}"""
        val decoded = OmniFitJson.decodeFromString(CatalogExercise.serializer(), legacyJson)
        assertEquals(MuscleGroup.PETTO, decoded.muscleGroup)
        assertEquals(MuscleGroup.DORSO, MuscleGroup.fromStored("TIRATA"))
        assertEquals(MuscleGroup.ADDOME, MuscleGroup.fromStored("CORE"))
    }

    @Test
    fun searchRanksNamePrefixFirstAndExcludesRemovedSplitSquatAliases() {
        val catalog = DefaultCatalog.exercises.sortedBy { it.name }
        val squatResults = CatalogMatcher.filterCatalog(catalog, query = "squat")
        val ids = squatResults.map { it.id }

        assertTrue("squat_corpo_libero" in ids)
        assertTrue("squat_jump" in ids)
        assertTrue("affondi_multipower" !in ids)
        assertTrue("affondi_sul_posto_manubri" !in ids)

        // All names starting with "Squat" must come before "Front Squat" / "Goblet Squat" / "Hack Squat"
        val firstNonPrefixIdx = squatResults.indexOfFirst { !it.name.lowercase().startsWith("squat") }
        val lastPrefixIdx = squatResults.indexOfLast { it.name.lowercase().startsWith("squat") }
        assertTrue(lastPrefixIdx < firstNonPrefixIdx)
    }
}
