package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveSessionDraft

object SessionStopwatch {
    fun isRunning(draft: ActiveSessionDraft): Boolean =
        draft.timerRunningSinceEpochMs != null

    fun hasStarted(draft: ActiveSessionDraft): Boolean =
        draft.accumulatedElapsedSec > 0 || draft.timerRunningSinceEpochMs != null

    fun currentElapsedSec(draft: ActiveSessionDraft, nowEpochMs: Long): Int {
        val base = draft.accumulatedElapsedSec.coerceAtLeast(0)
        val runningSince = draft.timerRunningSinceEpochMs ?: return base
        val deltaSec = ((nowEpochMs - runningSince) / 1000L).toInt().coerceAtLeast(0)
        return (base + deltaSec).coerceAtLeast(0)
    }

    fun startOrResume(draft: ActiveSessionDraft, nowEpochMs: Long): ActiveSessionDraft {
        if (isRunning(draft)) return draft
        val effectiveStart = if (!hasStarted(draft)) nowEpochMs else draft.startedAtEpochMs
        return draft.copy(
            startedAtEpochMs = effectiveStart,
            timerRunningSinceEpochMs = nowEpochMs
        )
    }

    fun pause(draft: ActiveSessionDraft, nowEpochMs: Long): ActiveSessionDraft {
        if (!isRunning(draft)) return draft
        return draft.copy(
            accumulatedElapsedSec = currentElapsedSec(draft, nowEpochMs),
            timerRunningSinceEpochMs = null
        )
    }

    fun reset(draft: ActiveSessionDraft, nowEpochMs: Long): ActiveSessionDraft =
        draft.copy(
            startedAtEpochMs = nowEpochMs,
            accumulatedElapsedSec = 0,
            timerRunningSinceEpochMs = null
        )
}
