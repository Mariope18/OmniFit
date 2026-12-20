package com.omnifit.shared.domain

import com.omnifit.shared.model.CatalogExercise

object CatalogMatcher {
    private const val MATCH_THRESHOLD = 0.65

    private val stopWords = setOf(
        "con", "a", "al", "alla", "di", "del", "della", "dei", "in", "su", "per", "the", "and"
    )
    private val nonAlphaNumRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeText(raw: String): String {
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
        val cleaned = nonAlphaNumRegex.replace(sb.toString(), " ")
        val filtered = multiSpaceRegex.split(cleaned.trim())
            .filter { it.isNotEmpty() && it !in stopWords }
        return filtered.joinToString(" ")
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
