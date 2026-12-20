package com.omnifit.shared.domain

import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.DefaultCatalog
import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.ProgramExercise

data class ParsedKeepExercise(
    val rawName: String,
    val name: String,
    val catalogId: String? = null,
    val matchedCatalog: CatalogExercise? = null,
    val isUnilateral: Boolean = false,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val targetSec: Int? = null,
    val setsCount: Int = 3,
    val repsSpec: String = "10",
    val restSec: Int = 90,
    val rirTarget: Double? = null,
    val tempo: String? = null,
    val previousWeightHintKg: Double? = null,
    val note: String = "",
    val supersetWithNext: Boolean = false
) {
    fun toProgramExercise(id: String): ProgramExercise = ProgramExercise(
        id = id,
        catalogId = catalogId,
        name = name,
        setsCount = setsCount,
        repsSpec = repsSpec,
        restSec = restSec,
        rirTarget = rirTarget,
        tempo = tempo,
        isBodyweight = isBodyweight,
        isTimed = isTimed,
        targetSec = targetSec,
        isUnilateral = isUnilateral,
        fixedNote = note,
        supersetWithNext = supersetWithNext,
        previousWeightHintKg = previousWeightHintKg
    )
}

object KeepWorkoutParser {
    private val leadingPlusRegex = Regex("^\\+\\s+")
    private val leadingSupersetRegex = Regex("^(?:ss|superset)\\s*:\\s*", RegexOption.IGNORE_CASE)
    private val inlineSupersetSplitRegex = Regex("\\s+\\+\\s+")
    private val noteSplitRegex = Regex("\\s+[-–]\\s+")
    private val restRegex = Regex("\\brec\\.?\\s*(\\d+\\s*['’]\\s*\\d*\\s*[\"”]?|\\d+\\s*(?:min|m|s)?)", RegexOption.IGNORE_CASE)
    private val restMmSsRegex = Regex("^(\\d+)\\s*['’]\\s*(\\d+)?\\s*[\"”]?$")
    private val restMinRegex = Regex("^(\\d+)\\s*(?:min|m)$")
    private val restSecRegex = Regex("^(\\d+)\\s*s?$")
    private val rirRegex = Regex("@?\\brir\\s*:?\\s*(\\d+(?:[.,]\\d+)?)", RegexOption.IGNORE_CASE)
    private val rpeRegex = Regex("@?\\brpe\\s*:?\\s*(\\d+(?:[.,]\\d+)?)", RegexOption.IGNORE_CASE)
    private val tempoRegex = Regex("\\b(\\d-\\d-\\d-\\d)\\b")
    private val bodyweightRegex = Regex("\\b(bw|corpo\\s+libero)\\b", RegexOption.IGNORE_CASE)
    private val weightKgRegex = Regex("(\\d+(?:[.,]\\d+)?)\\s*kg\\b", RegexOption.IGNORE_CASE)
    private val timedRegex = Regex("(\\d+)\\s*[x×]\\s*(\\d+)\\s*(?:s|sec|\")\\b", RegexOption.IGNORE_CASE)
    private val maxRegex = Regex("(\\d+)\\s*[x×]\\s*max\\b", RegexOption.IGNORE_CASE)
    private val standardRepsRegex = Regex("(\\d+)\\s*[x×]\\s*(\\d+(?:\\s*[-–]\\s*\\d+)?)")
    private val pyramidRegex = Regex("\\b(\\d{1,3}(?:\\s*/\\s*\\d{1,3}){1,6})\\b")
    private val multiSpaceRegex = Regex("\\s{2,}")
    private val trailingPunctRegex = Regex("[,:;@]+$")
    private val leadingIntRegex = Regex("^\\d+")

    fun parseKeepText(
        text: String,
        catalog: List<CatalogExercise> = DefaultCatalog.exercises
    ): List<ParsedKeepExercise> {
        val result = mutableListOf<ParsedKeepExercise>()
        val lines = text
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        for (rawLine in lines) {
            var line = rawLine
            val continuesPrev = leadingPlusRegex.containsMatchIn(line)
            if (continuesPrev) {
                line = leadingPlusRegex.replaceFirst(line, "").trim()
                if (result.isNotEmpty()) {
                    result[result.lastIndex] = result.last().copy(supersetWithNext = true)
                }
            }

            line = leadingSupersetRegex.replaceFirst(line, "").trim()
            val segments = inlineSupersetSplitRegex.split(line)
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            segments.forEachIndexed { idx, segment ->
                val parsed = parseSegment(segment, catalog)
                result.add(
                    if (idx < segments.lastIndex) parsed.copy(supersetWithNext = true) else parsed
                )
            }
        }
        return result
    }

    fun serializeToKeepText(
        exercises: List<ProgramExercise>,
        effortScale: EffortScale = EffortScale.RIR
    ): String {
        return exercises.mapIndexed { idx, ex ->
            val prefix = if (idx > 0 && exercises[idx - 1].supersetWithNext) "+ " else ""
            val count = ex.setsCount.coerceAtLeast(1)
            val spec = ex.repsSpec.ifBlank {
                if (ex.isTimed) "${ex.targetSec ?: 45}s" else "10"
            }
            val setsRepsPart = if (spec.contains('/')) spec else "${count}x$spec"

            val parts = mutableListOf("$prefix${ex.name} $setsRepsPart")
            if (ex.isBodyweight) {
                parts.add("BW")
            }
            ex.rirTarget?.let { canonicalRir ->
                val displayVal = EffortScaleConverter.toDisplayValue(canonicalRir, effortScale)
                val formatted = EffortScaleConverter.formatEffortNumber(displayVal)
                parts.add("${effortScale.name} $formatted")
            }
            ex.tempo?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
            if (ex.restSec > 0) {
                if (ex.restSec >= 60 && ex.restSec % 60 == 0) {
                    parts.add("rec ${ex.restSec / 60}'")
                } else {
                    parts.add("rec ${ex.restSec}s")
                }
            }
            if (ex.fixedNote.isNotBlank()) {
                parts.add("- ${ex.fixedNote.trim()}")
            }
            parts.joinToString(" ")
        }.joinToString("\n")
    }

    private fun parseRestToSeconds(raw: String): Int? {
        val s = raw.lowercase().trim()
        restMmSsRegex.matchEntire(s)?.let { m ->
            val mins = m.groupValues[1].toIntOrNull() ?: return null
            val secs = m.groupValues[2].toIntOrNull() ?: 0
            return mins * 60 + secs
        }
        restMinRegex.matchEntire(s)?.let { m ->
            val mins = m.groupValues[1].toIntOrNull() ?: return null
            return mins * 60
        }
        restSecRegex.matchEntire(s)?.let { m ->
            return m.groupValues[1].toIntOrNull()
        }
        return null
    }

    private fun parseSegment(rawSeg: String, catalog: List<CatalogExercise>): ParsedKeepExercise {
        val noteParts = noteSplitRegex.split(rawSeg)
        var main = noteParts.firstOrNull().orEmpty().trim()
        val note = if (noteParts.size > 1) noteParts.drop(1).joinToString(" - ").trim() else ""

        var restSec = 90
        var rirTarget: Double? = null
        var tempo: String? = null
        var isBw = false
        var isTimed = false
        var targetSec: Int? = null
        var sets = 3
        var repsSpec = "10"
        var previousWeightHintKg: Double? = null

        // 1. Rest: rec 1'30 | rec 2' | rec 90s | rec 2 min | rec 90
        restRegex.find(main)?.let { match ->
            val parsedRest = parseRestToSeconds(match.groupValues[1])
            if (parsedRest != null && parsedRest >= 10) {
                restSec = parsedRest
            }
            main = main.replace(match.value, " ")
        }

        // 2. Effort: RIR or RPE (stored canonically as RIR)
        rirRegex.find(main)?.let { match ->
            val parsedRir = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (parsedRir != null) {
                rirTarget = parsedRir.coerceIn(0.0, 10.0)
            }
            main = main.replace(match.value, " ")
        } ?: rpeRegex.find(main)?.let { match ->
            val parsedRpe = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (parsedRpe != null) {
                rirTarget = EffortScaleConverter.rpeToRir(parsedRpe)
            }
            main = main.replace(match.value, " ")
        }

        // 3. Tempo: 4-part pattern like 3-1-1-0 (extract BEFORE pyramid!)
        tempoRegex.find(main)?.let { match ->
            tempo = match.groupValues[1]
            main = main.replace(match.value, " ")
        }

        // 4. Bodyweight keyword
        if (bodyweightRegex.containsMatchIn(main)) {
            isBw = true
            main = bodyweightRegex.replace(main, " ")
        }

        // 5. Optional old weight (saved strictly as faint previous reference)
        weightKgRegex.find(main)?.let { match ->
            previousWeightHintKg = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            main = main.replace(match.value, " ")
        }

        // 6. Sets & Reps / Timed / Max / Pyramid (strict order)
        val timedMatch = timedRegex.find(main)
        if (timedMatch != null) {
            sets = (timedMatch.groupValues[1].toIntOrNull() ?: 3).coerceIn(1, 10)
            targetSec = (timedMatch.groupValues[2].toIntOrNull() ?: 45).coerceAtLeast(5)
            repsSpec = "${targetSec}s"
            isTimed = true
            main = main.replace(timedMatch.value, " ")
        } else {
            val maxMatch = maxRegex.find(main)
            if (maxMatch != null) {
                sets = (maxMatch.groupValues[1].toIntOrNull() ?: 3).coerceIn(1, 10)
                repsSpec = "MAX"
                main = main.replace(maxMatch.value, " ")
            } else {
                val stdMatch = standardRepsRegex.find(main)
                if (stdMatch != null) {
                    sets = (stdMatch.groupValues[1].toIntOrNull() ?: 3).coerceIn(1, 10)
                    repsSpec = stdMatch.groupValues[2]
                        .replace(" ", "")
                        .replace('–', '-')
                    main = main.replace(stdMatch.value, " ")
                } else {
                    val pyrMatch = pyramidRegex.find(main)
                    if (pyrMatch != null) {
                        val nums = pyrMatch.groupValues[1]
                            .split('/')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        sets = nums.size.coerceIn(1, 10)
                        repsSpec = nums.joinToString("/")
                        main = main.replace(pyrMatch.value, " ")
                    }
                }
            }
        }

        val cleanedName = trailingPunctRegex.replace(
            multiSpaceRegex.replace(main, " ").trim(),
            ""
        ).trim().ifEmpty { "Esercizio" }

        val matched = CatalogMatcher.match(cleanedName, catalog)
        var isUnilateral = false
        if (matched != null) {
            isUnilateral = matched.isUnilateral
            if (matched.isBodyweight) isBw = true
            if (matched.isTimed) {
                isTimed = true
                if (targetSec == null) {
                    targetSec = leadingIntRegex.find(repsSpec)?.value?.toIntOrNull()
                }
            }
        }

        return ParsedKeepExercise(
            rawName = cleanedName,
            name = matched?.name ?: cleanedName,
            catalogId = matched?.id,
            matchedCatalog = matched,
            isUnilateral = isUnilateral,
            isBodyweight = isBw,
            isTimed = isTimed,
            targetSec = targetSec,
            setsCount = sets,
            repsSpec = repsSpec,
            restSec = restSec,
            rirTarget = rirTarget,
            tempo = tempo,
            previousWeightHintKg = previousWeightHintKg,
            note = note,
            supersetWithNext = false
        )
    }
}
