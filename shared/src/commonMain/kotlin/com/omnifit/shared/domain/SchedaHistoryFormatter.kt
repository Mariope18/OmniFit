package com.omnifit.shared.domain

import com.omnifit.shared.model.EffortScale
import com.omnifit.shared.model.LoggedExercise
import com.omnifit.shared.model.LoggedSet
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.WorkoutSessionLog
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

data class SchedaHistorySummary(
    val sessionsCount: Int,
    val totalSetsCompleted: Int,
    val totalVolumeKg: Double,
    val totalDurationSec: Int,
    val firstSessionEpochMs: Long?,
    val lastSessionEpochMs: Long?
)

data class ExerciseProgressEntry(
    val sessionId: String,
    val completedAtEpochMs: Long,
    val weekNumber: Int?,
    val workoutName: String,
    val dayLabel: String? = null,
    val maxWeightKg: Double?,
    val totalReps: Int? = null,
    val setsSummary: String,
    val bestRir: Double?,
    val todayNote: String,
    val isBodyweight: Boolean,
    val isTimed: Boolean
)

data class ExerciseProgressGroup(
    val key: String,
    val name: String,
    val isBodyweight: Boolean,
    val isTimed: Boolean,
    val entries: List<ExerciseProgressEntry>,
    val deltaWeightKg: Double?,
    val deltaReps: Int? = null
)

object SchedaHistoryFormatter {
    private val GIORNO_NUM_REGEX = Regex("\\bGiorno\\s+(\\d+)\\b", RegexOption.IGNORE_CASE)
    private val DAY_INDEX_SUFFIX_REGEX = Regex("_[A-Za-z]_(\\d+)$")

    fun formatSessionTitle(scheda: Mesocycle, log: WorkoutSessionLog): String {
        val raw = log.workoutName.trim()
        val schedaPrefix = "${scheda.name.trim()} · "
        val withoutScheda = if (scheda.name.isNotBlank() && raw.startsWith(schedaPrefix, ignoreCase = true)) {
            raw.drop(schedaPrefix.length).trim()
        } else {
            raw
        }
        val wk = log.weekNumber
        if (wk == null) return withoutScheda.ifBlank { raw }
        val weekTokenRegex = Regex("(^|\\s|·)S$wk(\\s|·|$)", RegexOption.IGNORE_CASE)
        return if (weekTokenRegex.containsMatchIn(withoutScheda)) {
            withoutScheda
        } else {
            "S$wk · ${withoutScheda.ifBlank { raw }}"
        }
    }

    fun resolveShortDayLabel(scheda: Mesocycle, log: WorkoutSessionLog): String? {
        val targetCanonical = ExerciseHistoryResolver.canonicalDayKey(log.workoutDayId)
        val candidateLists = listOfNotNull(
            log.weekNumber?.let { wk -> scheda.weeks.firstOrNull { it.weekNumber == wk }?.days },
            scheda.weeks.firstOrNull()?.days,
            scheda.templateDays
        )
        for (days in candidateLists) {
            val idx = days.indexOfFirst { d ->
                d.id == log.workoutDayId ||
                    (targetCanonical.isNotEmpty() && ExerciseHistoryResolver.canonicalDayKey(d.id) == targetCanonical)
            }
            if (idx >= 0) return "G${idx + 1}"
        }
        GIORNO_NUM_REGEX.find(log.workoutName)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return "G$it"
        }
        DAY_INDEX_SUFFIX_REGEX.find(log.workoutDayId)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return "G${it + 1}"
        }
        return null
    }

    fun filterLogsForScheda(
        scheda: Mesocycle,
        allLogs: List<WorkoutSessionLog>
    ): List<WorkoutSessionLog> = allLogs
        .filter { it.mesocycleId == scheda.id }
        .sortedByDescending { it.completedAtEpochMs }

    fun summarize(logs: List<WorkoutSessionLog>): SchedaHistorySummary {
        if (logs.isEmpty()) {
            return SchedaHistorySummary(
                sessionsCount = 0,
                totalSetsCompleted = 0,
                totalVolumeKg = 0.0,
                totalDurationSec = 0,
                firstSessionEpochMs = null,
                lastSessionEpochMs = null
            )
        }
        var totalSets = 0
        var totalVolume = 0.0
        var totalDuration = 0
        var minTs = Long.MAX_VALUE
        var maxTs = Long.MIN_VALUE

        logs.forEach { log ->
            if (log.completedAtEpochMs < minTs) minTs = log.completedAtEpochMs
            if (log.completedAtEpochMs > maxTs) maxTs = log.completedAtEpochMs
            totalDuration += log.durationSec.coerceAtLeast(0)
            log.exercises.forEach { ex ->
                val effectiveSets = effectiveSetsOf(ex)
                totalSets += effectiveSets.size
                if (!ex.isTimed) {
                    effectiveSets.forEach { set ->
                        val w = set.weightKg ?: 0.0
                        val r = set.reps ?: 0
                        if (w > 0.0 && r > 0) {
                            totalVolume += w * r
                        }
                    }
                }
            }
        }

        return SchedaHistorySummary(
            sessionsCount = logs.size,
            totalSetsCompleted = totalSets,
            totalVolumeKg = totalVolume,
            totalDurationSec = totalDuration,
            firstSessionEpochMs = if (minTs == Long.MAX_VALUE) null else minTs,
            lastSessionEpochMs = if (maxTs == Long.MIN_VALUE) null else maxTs
        )
    }

    fun groupByExercise(
        scheda: Mesocycle,
        logs: List<WorkoutSessionLog>
    ): List<ExerciseProgressGroup> {
        if (logs.isEmpty()) return emptyList()

        val orderedKeys = LinkedHashSet<String>()
        val allDays = scheda.templateDays + scheda.weeks.flatMap { it.days }
        allDays.forEach { day ->
            day.exercises.forEach { ex ->
                orderedKeys.add(exerciseKey(ex.catalogId, ex.name))
            }
        }

        val chronoLogs = logs.sortedBy { it.completedAtEpochMs }
        val entriesByKey = LinkedHashMap<String, MutableList<ExerciseProgressEntry>>()
        val metaByKey = LinkedHashMap<String, Triple<String, Boolean, Boolean>>()

        chronoLogs.forEach { log ->
            val dayLabel = resolveShortDayLabel(scheda, log)
            log.exercises.forEach { ex ->
                val effective = effectiveSetsOf(ex)
                if (effective.isEmpty()) return@forEach
                val key = exerciseKey(ex.catalogId, ex.name)
                orderedKeys.add(key)
                metaByKey[key] = Triple(ex.name, ex.isBodyweight, ex.isTimed)
                val maxWeight = if (ex.isTimed) {
                    null
                } else {
                    effective.mapNotNull { it.weightKg?.takeIf { w -> w > 0.0 } }.maxOrNull()
                }
                val totalReps = if (!ex.isTimed) {
                    effective.mapNotNull { it.reps }.takeIf { it.isNotEmpty() }?.sum()
                } else {
                    null
                }
                val bestRir = effective.mapNotNull { it.rir }.minOrNull()
                val summary = formatCompactExerciseSets(ex, effective)
                entriesByKey.getOrPut(key) { mutableListOf() }.add(
                    ExerciseProgressEntry(
                        sessionId = log.id,
                        completedAtEpochMs = log.completedAtEpochMs,
                        weekNumber = log.weekNumber,
                        workoutName = log.workoutName,
                        dayLabel = dayLabel,
                        maxWeightKg = maxWeight,
                        totalReps = totalReps,
                        setsSummary = summary,
                        bestRir = bestRir,
                        todayNote = ex.todayNote.trim(),
                        isBodyweight = ex.isBodyweight,
                        isTimed = ex.isTimed
                    )
                )
            }
        }

        return orderedKeys.mapNotNull { key ->
            val entries = entriesByKey[key] ?: return@mapNotNull null
            val (name, isBw, isTimed) = metaByKey[key] ?: return@mapNotNull null
            val weightedEntries = entries.mapNotNull { it.maxWeightKg }
            val deltaW = if (weightedEntries.size >= 2) {
                (weightedEntries.last() - weightedEntries.first()).takeIf { abs(it) > 1e-6 }
            } else {
                null
            }
            val allUnweighted = entries.all { it.maxWeightKg == null }
            val firstReps = entries.firstOrNull { it.totalReps != null }?.totalReps
            val lastReps = entries.lastOrNull { it.totalReps != null }?.totalReps
            val deltaReps = if (allUnweighted && !isTimed && entries.size >= 2 && firstReps != null && lastReps != null) {
                (lastReps - firstReps).takeIf { it != 0 }
            } else {
                null
            }
            ExerciseProgressGroup(
                key = key,
                name = name,
                isBodyweight = isBw,
                isTimed = isTimed,
                entries = entries,
                deltaWeightKg = deltaW,
                deltaReps = deltaReps
            )
        }
    }

    fun formatSetLine(
        ex: LoggedExercise,
        set: LoggedSet,
        effortScale: EffortScale
    ): String = buildString {
        val w = set.weightKg?.takeIf { it > 0.0 }
        if (ex.isTimed) {
            append("${set.durationSec ?: set.reps ?: 0}s")
        } else if (w != null) {
            val r = set.reps?.toString() ?: "—"
            if (ex.isBodyweight) {
                append("BW +${fmtNum(w)} kg × $r")
            } else {
                append("${fmtNum(w)} kg × $r")
            }
        } else {
            append("BW × ${set.reps ?: 0}")
        }
        set.rir?.let { rir ->
            val disp = EffortScaleConverter.toDisplayValue(rir, effortScale)
            append(" · ${effortScale.name} ${EffortScaleConverter.formatEffortNumber(disp)}")
        }
    }

    fun formatPlainText(
        scheda: Mesocycle,
        logs: List<WorkoutSessionLog>,
        effortScale: EffortScale,
        formatDate: (Long) -> String
    ): String {
        val summary = summarize(logs)
        val sortedLogs = logs.sortedByDescending { it.completedAtEpochMs }
        val groups = groupByExercise(scheda, logs)

        return buildString {
            appendLine("ARCHIVIO SCHEDA · ${scheda.name}")
            if (summary.sessionsCount == 0) {
                appendLine("Nessuna seduta registrata per questa scheda.")
                return@buildString
            }
            val period = if (summary.firstSessionEpochMs != null && summary.lastSessionEpochMs != null) {
                val first = formatDate(summary.firstSessionEpochMs)
                val last = formatDate(summary.lastSessionEpochMs)
                if (first == last) first else "$first → $last"
            } else {
                "—"
            }
            appendLine("Periodo: $period")
            append("Sedute: ${summary.sessionsCount} · Serie: ${summary.totalSetsCompleted}")
            if (summary.totalVolumeKg > 0.0) {
                append(" · Volume: ${fmtNum(summary.totalVolumeKg, 0)} kg")
            }
            if (summary.totalDurationSec > 0) {
                append(" · Tempo: ${fmtDuration(summary.totalDurationSec)}")
            }
            appendLine()

            appendLine()
            appendLine("=== SEDUTE SVOLTE ===")
            sortedLogs.forEach { log ->
                appendLine()
                val title = formatSessionTitle(scheda, log)
                val durTag = if (log.durationSec > 0) " · ${fmtDuration(log.durationSec)}" else ""
                appendLine("${formatDate(log.completedAtEpochMs)} · $title$durTag")
                if (log.sessionNote.isNotBlank()) {
                    appendLine("  Nota seduta: ${log.sessionNote.trim()}")
                }
                log.exercises.forEach { ex ->
                    val effective = effectiveSetsOf(ex)
                    if (effective.isEmpty()) return@forEach
                    val setsTxt = effective.joinToString(" | ") { formatSetLine(ex, it, effortScale) }
                    appendLine("  - ${ex.name}: $setsTxt")
                    if (ex.todayNote.isNotBlank()) {
                        appendLine("    Note: ${ex.todayNote.trim()}")
                    }
                }
            }

            if (groups.isNotEmpty()) {
                appendLine()
                appendLine("=== PROGRESSIONE PER ESERCIZIO ===")
                groups.forEach { g ->
                    val deltaTxt = when {
                        g.deltaWeightKg != null -> {
                            val sign = if (g.deltaWeightKg > 0) "+" else ""
                            " ($sign${fmtNum(g.deltaWeightKg)} kg)"
                        }
                        g.deltaReps != null -> {
                            val sign = if (g.deltaReps > 0) "+" else ""
                            " ($sign${g.deltaReps} rep)"
                        }
                        else -> ""
                    }
                    appendLine()
                    appendLine("${g.name}$deltaTxt")
                    g.entries.forEach { e ->
                        val wkTag = e.weekNumber?.let { " · S$it" } ?: ""
                        val dayTag = e.dayLabel?.let { " · $it" } ?: ""
                        appendLine("  ${formatDate(e.completedAtEpochMs)}$wkTag$dayTag: ${e.setsSummary}")
                    }
                }
            }
        }.trimEnd()
    }

    fun formatPrintableHtml(
        scheda: Mesocycle,
        logs: List<WorkoutSessionLog>,
        effortScale: EffortScale,
        formatDate: (Long) -> String
    ): String {
        val summary = summarize(logs)
        val sortedLogs = logs.sortedByDescending { it.completedAtEpochMs }
        val groups = groupByExercise(scheda, logs)
        val period = if (summary.firstSessionEpochMs != null && summary.lastSessionEpochMs != null) {
            val first = formatDate(summary.firstSessionEpochMs)
            val last = formatDate(summary.lastSessionEpochMs)
            if (first == last) first else "$first &rarr; $last"
        } else {
            "&mdash;"
        }

        return buildString {
            appendLine("<!DOCTYPE html><html lang=\"it\"><head><meta charset=\"UTF-8\">")
            appendLine("<title>Archivio ${esc(scheda.name)}</title>")
            appendLine(
                """
                <style>
                  body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; color: #111827; margin: 20px; font-size: 12px; line-height: 1.45; }
                  h1 { font-size: 20px; margin: 0 0 4px 0; }
                  .sub { color: #6B7280; margin-bottom: 14px; }
                  .kpis { display: flex; gap: 10px; margin-bottom: 18px; }
                  .kpi { border: 1px solid #D1D5DB; border-radius: 8px; padding: 8px 12px; flex: 1; }
                  .kpi-label { font-size: 10px; text-transform: uppercase; color: #6B7280; font-weight: 700; }
                  .kpi-val { font-size: 15px; font-weight: 800; margin-top: 2px; }
                  h2 { font-size: 14px; margin: 18px 0 8px 0; border-bottom: 2px solid #111827; padding-bottom: 3px; }
                  .session { border: 1px solid #E5E7EB; border-radius: 8px; padding: 10px 12px; margin-bottom: 10px; page-break-inside: avoid; }
                  .session-head { font-weight: 700; font-size: 13px; margin-bottom: 6px; }
                  .note { color: #4B5563; font-style: italic; margin: 3px 0 6px 0; }
                  table { width: 100%; border-collapse: collapse; margin-top: 4px; }
                  th, td { text-align: left; padding: 4px 6px; border-bottom: 1px solid #F3F4F6; vertical-align: top; }
                  th { font-size: 10px; text-transform: uppercase; color: #6B7280; }
                  .delta { font-weight: 700; color: #059669; }
                  .delta-neg { font-weight: 700; color: #DC2626; }
                </style>
                """.trimIndent()
            )
            appendLine("</head><body>")
            appendLine("<h1>${esc(scheda.name)}</h1>")
            appendLine("<div class=\"sub\">Archivio Scheda &middot; Periodo: $period</div>")
            appendLine("<div class=\"kpis\">")
            appendLine("<div class=\"kpi\"><div class=\"kpi-label\">Sedute</div><div class=\"kpi-val\">${summary.sessionsCount}</div></div>")
            appendLine("<div class=\"kpi\"><div class=\"kpi-label\">Serie</div><div class=\"kpi-val\">${summary.totalSetsCompleted}</div></div>")
            appendLine("<div class=\"kpi\"><div class=\"kpi-label\">Volume</div><div class=\"kpi-val\">${fmtNum(summary.totalVolumeKg, 0)} kg</div></div>")
            appendLine("<div class=\"kpi\"><div class=\"kpi-label\">Tempo</div><div class=\"kpi-val\">${fmtDuration(summary.totalDurationSec)}</div></div>")
            appendLine("</div>")

            appendLine("<h2>Sedute svolte</h2>")
            sortedLogs.forEach { log ->
                val title = formatSessionTitle(scheda, log)
                val durTag = if (log.durationSec > 0) " &middot; ${fmtDuration(log.durationSec)}" else ""
                appendLine("<div class=\"session\">")
                appendLine("<div class=\"session-head\">${esc(formatDate(log.completedAtEpochMs))} &middot; ${esc(title)}$durTag</div>")
                if (log.sessionNote.isNotBlank()) {
                    appendLine("<div class=\"note\">Nota seduta: ${esc(log.sessionNote.trim())}</div>")
                }
                appendLine("<table><tr><th>Esercizio</th><th>Serie svolte</th></tr>")
                log.exercises.forEach { ex ->
                    val effective = effectiveSetsOf(ex)
                    if (effective.isEmpty()) return@forEach
                    val setsHtml = effective.joinToString(" &nbsp;|&nbsp; ") { esc(formatSetLine(ex, it, effortScale)) }
                    val noteHtml = if (ex.todayNote.isNotBlank()) "<div class=\"note\">${esc(ex.todayNote.trim())}</div>" else ""
                    appendLine("<tr><td><strong>${esc(ex.name)}</strong>$noteHtml</td><td>$setsHtml</td></tr>")
                }
                appendLine("</table></div>")
            }

            if (groups.isNotEmpty()) {
                appendLine("<h2>Progressione per esercizio</h2>")
                groups.forEach { g ->
                    val deltaHtml = when {
                        g.deltaWeightKg != null -> {
                            val cls = if (g.deltaWeightKg > 0) "delta" else "delta-neg"
                            val sign = if (g.deltaWeightKg > 0) "+" else ""
                            " <span class=\"$cls\">($sign${fmtNum(g.deltaWeightKg)} kg)</span>"
                        }
                        g.deltaReps != null -> {
                            val cls = if (g.deltaReps > 0) "delta" else "delta-neg"
                            val sign = if (g.deltaReps > 0) "+" else ""
                            " <span class=\"$cls\">($sign${g.deltaReps} rep)</span>"
                        }
                        else -> ""
                    }
                    appendLine("<div class=\"session\">")
                    appendLine("<div class=\"session-head\">${esc(g.name)}$deltaHtml</div>")
                    appendLine("<table><tr><th>Data</th><th>Prestazione</th></tr>")
                    g.entries.forEach { e ->
                        val wkTag = e.weekNumber?.let { " · S$it" } ?: ""
                        val dayTag = e.dayLabel?.let { " · $it" } ?: ""
                        appendLine("<tr><td>${esc("${formatDate(e.completedAtEpochMs)}$wkTag$dayTag")}</td><td>${esc(e.setsSummary)}</td></tr>")
                    }
                    appendLine("</table></div>")
                }
            }

            appendLine("</body></html>")
        }
    }

    private fun effectiveSetsOf(ex: LoggedExercise): List<LoggedSet> {
        val completed = ex.sets.filter { it.completed }
        return if (completed.isNotEmpty()) completed else ex.sets
    }

    private fun exerciseKey(catalogId: String?, name: String): String =
        catalogId?.takeIf { it.isNotBlank() } ?: name.trim().lowercase()

    private fun formatCompactExerciseSets(ex: LoggedExercise, sets: List<LoggedSet>): String {
        if (ex.isTimed) {
            return sets.joinToString("·") { "${it.durationSec ?: it.reps ?: 0}s" }
        }
        val repsJoined = sets.joinToString("·") { (it.reps ?: 0).toString() }
        val normalizedWeights = sets.map { it.weightKg?.takeIf { w -> w > 0.0 } }
        val distinctWeights = normalizedWeights.distinct()
        return when {
            distinctWeights.size == 1 && distinctWeights.first() == null -> "BW × $repsJoined"
            distinctWeights.size == 1 && distinctWeights.first() != null -> {
                val w = distinctWeights.first()!!
                if (ex.isBodyweight) "BW +${fmtNum(w)} kg × $repsJoined" else "${fmtNum(w)} kg × $repsJoined"
            }
            else -> sets.joinToString(" | ") { s ->
                val w = s.weightKg?.takeIf { it > 0.0 }
                val r = s.reps ?: 0
                when {
                    w == null -> "BW × $r"
                    ex.isBodyweight -> "BW +${fmtNum(w)} kg × $r"
                    else -> "${fmtNum(w)} kg × $r"
                }
            }
        }
    }

    private fun fmtNum(value: Double, maxDecimals: Int = 2): String {
        val factor = 10.0.pow(maxDecimals)
        val rounded = round(value * factor) / factor
        val asLong = rounded.toLong()
        if (rounded == asLong.toDouble()) return asLong.toString()
        val raw = rounded.toString()
        val trimmed = if (raw.contains('.')) raw.trimEnd('0').trimEnd('.') else raw
        return trimmed.replace('.', ',')
    }

    private fun fmtDuration(totalSec: Int): String {
        val mins = (totalSec.coerceAtLeast(0) + 30) / 60
        if (mins < 60) return "${mins} min"
        val h = mins / 60
        val m = mins % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }

    private fun esc(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
