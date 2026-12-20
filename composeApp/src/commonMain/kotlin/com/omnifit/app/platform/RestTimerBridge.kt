package com.omnifit.app.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow

data class RestTimerState(
    val isRunning: Boolean = false,
    val exerciseName: String = "",
    val remainingSec: Int = 0,
    val totalSec: Int = 0,
    val endAtEpochMs: Long = 0L
)

interface RestTimerController {
    val state: StateFlow<RestTimerState>
    fun start(durationSec: Int, exerciseName: String)
    fun adjustSeconds(deltaSec: Int)
    fun skip()
    fun playCompletionFeedback(soundEnabled: Boolean, vibrationEnabled: Boolean)
    fun triggerLightHaptic(vibrationEnabled: Boolean)
}

@Composable
expect fun rememberRestTimerController(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean
): RestTimerController

@Composable
expect fun KeepScreenAwakeEffect(enabled: Boolean)
