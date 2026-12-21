package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveProgramKind
import com.omnifit.shared.model.ActiveProgramSelection
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MesocycleWeek
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog

sealed interface ResolvedActiveProgram {
    data class ActiveMesocycle(
        val mesocycle: Mesocycle,
        val currentWeek: MesocycleWeek?,
        val nextSuggestedDay: WorkoutDayTemplate?
    ) : ResolvedActiveProgram

    data class ActiveSingle(
        val template: WorkoutDayTemplate
    ) : ResolvedActiveProgram
}

object ActiveProgramResolver {

    fun resolve(
        selection: ActiveProgramSelection?,
        mesocycles: List<Mesocycle>,
        templates: List<WorkoutDayTemplate>,
        logs: List<WorkoutSessionLog> = emptyList()
    ): ResolvedActiveProgram? {
        if (selection == null) return null
        return when (selection.kind) {
            ActiveProgramKind.SINGLE -> {
                val tpl = templates.firstOrNull { it.id == selection.id } ?: return null
                ResolvedActiveProgram.ActiveSingle(tpl)
            }
            ActiveProgramKind.MESOCYCLE -> {
                val meso = mesocycles.firstOrNull { it.id == selection.id } ?: return null
                val currentWeek = meso.weeks.firstOrNull { it.weekNumber == meso.selectedWeek }
                    ?: meso.weeks.firstOrNull()
                val nextDay = suggestNextDay(meso, currentWeek, logs)
                ResolvedActiveProgram.ActiveMesocycle(
                    mesocycle = meso,
                    currentWeek = currentWeek,
                    nextSuggestedDay = nextDay
                )
            }
        }
    }

    fun suggestNextDay(
        meso: Mesocycle,
        currentWeek: MesocycleWeek?,
        logs: List<WorkoutSessionLog>
    ): WorkoutDayTemplate? {
        val days = currentWeek?.days.orEmpty()
        if (days.isEmpty()) return null

        val lastLog = logs
            .filter { it.mesocycleId == meso.id }
            .maxByOrNull { it.completedAtEpochMs }
            ?: return days.first()

        val lastIdx = days.indexOfFirst { day ->
            day.id == lastLog.workoutDayId ||
                (day.name.isNotBlank() && lastLog.workoutName.contains(day.name, ignoreCase = true))
        }
        return if (lastIdx >= 0) {
            days[(lastIdx + 1) % days.size]
        } else {
            days.first()
        }
    }
}
