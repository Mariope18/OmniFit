package com.omnifit.shared.domain

import com.omnifit.shared.model.DefaultCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
