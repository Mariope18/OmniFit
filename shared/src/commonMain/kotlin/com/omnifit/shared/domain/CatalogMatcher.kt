package com.omnifit.shared.domain

import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup

object CatalogMatcher {
    private const val MATCH_THRESHOLD = 0.65

    private val stopWords = setOf(
        "con", "a", "al", "alla", "di", "del", "della", "dei", "in", "su", "per", "the", "and"
    )
    private val nonAlphaNumRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    private fun stripAccentsLower(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.lowercase()) {
            val mapped = when (ch) {
                'à', 'á', 'â', 'ä', 'ã', 'å' -> 'a'
                'è', 'é', 'ê', 'ë' -> 'e'
                'ì', 'í', 'î', 'ï' -> 'i'
                'ò', 'ó', 'ô', 'ö', 'õ' -> 'o'
                'ù', 'ú', 'û', 'ü' -> 'u'
                'ç' -> 'c'
                'ñ' -> 'n'
                else -> ch
            }
            sb.append(mapped)
        }
        return nonAlphaNumRegex.replace(sb.toString(), " ")
    }

    fun normalizeText(raw: String): String {
        val cleaned = stripAccentsLower(raw)
        val filtered = multiSpaceRegex.split(cleaned.trim())
            .filter { it.isNotEmpty() && it !in stopWords }
        return filtered.joinToString(" ")
    }

    fun normalizeSearchText(raw: String): String =
        multiSpaceRegex.split(stripAccentsLower(raw).trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    fun matchesSearch(exercise: CatalogExercise, query: String): Boolean {
        val normQuery = normalizeSearchText(query)
        if (normQuery.isEmpty()) return true
        val tokens = normQuery.split(' ')
        val haystack = buildString {
            append(normalizeSearchText(exercise.name))
            exercise.aliases.forEach { alias ->
                append(' ')
                append(normalizeSearchText(alias))
            }
            append(' ')
            append(normalizeSearchText(exercise.muscleGroup.label))
            exercise.subGroup?.let { sg ->
                append(' ')
                append(normalizeSearchText(sg.label))
            }
            append(' ')
            append(normalizeSearchText(exercise.equipment.label))
        }
        return tokens.all { token -> haystack.contains(token) }
    }

    fun filterCatalog(
        catalog: List<CatalogExercise>,
        query: String = "",
        muscleGroup: MuscleGroup? = null,
        subGroup: MuscleSubGroup? = null,
        equipment: EquipmentType? = null
    ): List<CatalogExercise> {
        val normQuery = normalizeSearchText(query)
        val filtered = catalog.filter { ex ->
            val matchMuscle = muscleGroup == null || ex.muscleGroup == muscleGroup
            val matchSub = subGroup == null || ex.subGroup == subGroup
            val matchEquip = equipment == null || ex.equipment == equipment
            matchMuscle && matchSub && matchEquip && matchesSearch(ex, query)
        }
        if (normQuery.isEmpty()) return filtered
        val tokens = normQuery.split(' ')
        return filtered.sortedBy { ex ->
            val normName = normalizeSearchText(ex.name)
            when {
                normName.startsWith(normQuery) -> 0
                normName.contains(normQuery) -> 1
                tokens.all { normName.contains(it) } -> 2
                else -> 3
            }
        }
    }

    fun match(rawName: String, catalog: List<CatalogExercise>): CatalogExercise? {
        val norm = normalizeText(rawName)
        if (norm.isEmpty()) return null
        val qTokens = norm.split(' ').filter { it.length >= 2 }
        if (qTokens.isEmpty()) return null

        var best: CatalogExercise? = null
        var bestScore = 0.0

        for (candidate in catalog) {
            val labels = buildList {
                add(candidate.name)
                addAll(candidate.aliases)
            }
            for (label in labels) {
                val cNorm = normalizeText(label)
                if (cNorm.isEmpty()) continue
                if (cNorm == norm) return candidate

                val score = scoreCandidate(norm, qTokens, cNorm)
                if (score > bestScore) {
                    bestScore = score
                    best = candidate
                }
            }
        }

        return if (bestScore >= MATCH_THRESHOLD) best else null
    }

    private fun scoreCandidate(norm: String, qTokens: List<String>, cNorm: String): Double {
        val cTokens = cNorm.split(' ').filter { it.length >= 2 }
        if (cTokens.isEmpty()) return 0.0

        var score = 0.0
        if (cNorm.contains(norm) && norm.length >= 4) {
            score = maxOf(score, 0.86)
        }
        if (norm.contains(cNorm) && cNorm.length >= 4) {
            score = maxOf(score, 0.82)
        }

        val hits = qTokens.count { qt ->
            cTokens.any { ct ->
                ct == qt || (qt.length >= 4 && ct.startsWith(qt)) || (ct.length >= 4 && qt.startsWith(ct))
            }
        }
        if (hits > 0) {
            val qCov = hits.toDouble() / qTokens.size.toDouble()
            val cCov = hits.toDouble() / cTokens.size.toDouble()
            val combined = qCov * 0.65 + cCov * 0.35
            score = maxOf(score, combined)
        }
        return score
    }
}
