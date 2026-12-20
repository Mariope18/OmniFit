package com.omnifit.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlin.math.ceil

@Composable
actual fun rememberRestTimerController(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean
): RestTimerController = remember {
    object : RestTimerController {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private val _state = MutableStateFlow(RestTimerState())
        override val state: StateFlow<RestTimerState> = _state.asStateFlow()
        private var ticker: Job? = null

        override fun start(durationSec: Int, exerciseName: String) {
            val safe = durationSec.coerceAtLeast(5)
            val endAt = Clock.System.now().toEpochMilliseconds() + safe * 1000L
            _state.value = RestTimerState(true, exerciseName, safe, safe, endAt)
            ticker?.cancel()
            ticker = scope.launch {
                while (_state.value.isRunning) {
                    val leftMs = _state.value.endAtEpochMs - Clock.System.now().toEpochMilliseconds()
                    if (leftMs <= 0L) {
                        _state.value = RestTimerState()
                        break
                    }
                    _state.value = _state.value.copy(remainingSec = ceil(leftMs / 1000.0).toInt())
                    delay(250L)
                }
            }
        }

        override fun adjustSeconds(deltaSec: Int) {
            val cur = _state.value
            if (!cur.isRunning) return
            val nextEnd = cur.endAtEpochMs + deltaSec * 1000L
            val leftMs = nextEnd - Clock.System.now().toEpochMilliseconds()
            if (leftMs <= 0L) {
                skip()
            } else {
                val leftSec = ceil(leftMs / 1000.0).toInt().coerceAtLeast(1)
                _state.value = cur.copy(remainingSec = leftSec, totalSec = maxOf(cur.totalSec, leftSec), endAtEpochMs = nextEnd)
            }
        }

        override fun skip() {
            ticker?.cancel()
            _state.value = RestTimerState()
        }

        override fun playCompletionFeedback(soundEnabled: Boolean, vibrationEnabled: Boolean) = Unit
        override fun triggerLightHaptic(vibrationEnabled: Boolean) = Unit
    }
}

@Composable
actual fun KeepScreenAwakeEffect(enabled: Boolean) = Unit
