package com.omnifit.app.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.StateFlow

@Composable
actual fun rememberRestTimerController(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean
): RestTimerController {
    val context = LocalContext.current.applicationContext
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Runs gracefully in-app even if denied */ }

    LaunchedEffect(soundEnabled, vibrationEnabled) {
        AndroidRestTimerManager.soundEnabled = soundEnabled
        AndroidRestTimerManager.vibrationEnabled = vibrationEnabled
    }

    return remember(context, permissionLauncher) {
        object : RestTimerController {
            override val state: StateFlow<RestTimerState> = AndroidRestTimerManager.state

            override fun start(durationSec: Int, exerciseName: String) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
                AndroidRestTimerManager.start(context, durationSec, exerciseName)
            }

            override fun adjustSeconds(deltaSec: Int) {
                AndroidRestTimerManager.adjustSeconds(context, deltaSec)
            }

            override fun skip() {
                AndroidRestTimerManager.skip(context)
            }

            override fun playCompletionFeedback(soundEnabled: Boolean, vibrationEnabled: Boolean) {
                AndroidRestTimerManager.playCompletionFeedback(context, soundEnabled, vibrationEnabled)
            }

            override fun triggerLightHaptic(vibrationEnabled: Boolean) {
                AndroidRestTimerManager.triggerLightHaptic(context, vibrationEnabled)
            }
        }
    }
}

@Composable
actual fun KeepScreenAwakeEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val window = context.findActivity()?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
