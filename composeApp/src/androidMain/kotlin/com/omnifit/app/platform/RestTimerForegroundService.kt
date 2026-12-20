package com.omnifit.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.omnifit.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil

object AndroidRestTimerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    @Volatile var soundEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    fun start(context: Context, durationSec: Int, exerciseName: String) {
        val safeDuration = durationSec.coerceAtLeast(5)
        val endAt = System.currentTimeMillis() + safeDuration * 1000L
        _state.value = RestTimerState(
            isRunning = true,
            exerciseName = exerciseName,
            remainingSec = safeDuration,
            totalSec = safeDuration,
            endAtEpochMs = endAt
        )
        startOrUpdateService(context, RestTimerForegroundService.ACTION_START)
        ensureTicker(context.applicationContext)
    }

    fun adjustSeconds(context: Context, deltaSec: Int) {
        val cur = _state.value
        if (!cur.isRunning) return
        val newEnd = cur.endAtEpochMs + deltaSec * 1000L
        val remainingMs = newEnd - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            finishTimer(context.applicationContext)
            return
        }
        val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
        _state.value = cur.copy(
            remainingSec = remainingSec,
            totalSec = maxOf(cur.totalSec, remainingSec),
            endAtEpochMs = newEnd
        )
        startOrUpdateService(context, RestTimerForegroundService.ACTION_REFRESH)
    }

    fun skip(context: Context) {
        tickerJob?.cancel()
        tickerJob = null
        _state.value = RestTimerState()
        stopServiceSafe(context)
    }

    private fun ensureTicker(appContext: Context) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val cur = _state.value
                if (!cur.isRunning) break
                val remainingMs = cur.endAtEpochMs - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    finishTimer(appContext)
                    break
                }
                val nextSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
                if (nextSec != cur.remainingSec) {
                    _state.value = cur.copy(remainingSec = nextSec)
                }
                delay(250L)
            }
        }
    }

    private fun finishTimer(appContext: Context) {
        tickerJob?.cancel()
        tickerJob = null
        _state.value = RestTimerState()
        stopServiceSafe(appContext)
        playCompletionFeedback(appContext, soundEnabled, vibrationEnabled)
    }

    fun playCompletionFeedback(context: Context, sound: Boolean, vibration: Boolean) {
        if (vibration) {
            runCatching {
                val vibrator = resolveVibrator(context)
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 140, 80, 180), -1))
            }
        }
        if (sound) {
            scope.launch {
                runCatching {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val attributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(attributes)
                        .build()
                    audioManager.requestAudioFocus(focusReq)
                    val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
                    delay(420L)
                    tone.release()
                    audioManager.abandonAudioFocusRequest(focusReq)
                }
            }
        }
    }

    fun triggerLightHaptic(context: Context, vibration: Boolean) {
        if (!vibration) return
        runCatching {
            val vibrator = resolveVibrator(context)
            vibrator?.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun startOrUpdateService(context: Context, action: String) {
        val intent = Intent(context, RestTimerForegroundService::class.java).apply {
            this.action = action
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private fun stopServiceSafe(context: Context) {
        runCatching {
            context.stopService(Intent(context, RestTimerForegroundService::class.java))
        }
    }
}

class RestTimerForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_MINUS_15 -> {
                AndroidRestTimerManager.adjustSeconds(applicationContext, -15)
                return START_NOT_STICKY
            }
            ACTION_PLUS_15 -> {
                AndroidRestTimerManager.adjustSeconds(applicationContext, 15)
                return START_NOT_STICKY
            }
            ACTION_SKIP -> {
                AndroidRestTimerManager.skip(applicationContext)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val state = AndroidRestTimerManager.state.value
        if (!state.isRunning) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(state)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(state: RestTimerState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Recupero · ${state.exerciseName}")
            .setContentText("Timer attivo in background")
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(state.endAtEpochMs)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "-15s", serviceActionIntent(1, ACTION_MINUS_15))
            .addAction(0, "+15s", serviceActionIntent(2, ACTION_PLUS_15))
            .addAction(0, "Salta", serviceActionIntent(3, ACTION_SKIP))
            .build()
    }

    private fun serviceActionIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, RestTimerForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Timer di Recupero",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Countdown live sulla schermata di blocco durante l'allenamento"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "omnifit_rest_timer"
        const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.omnifit.action.TIMER_START"
        const val ACTION_REFRESH = "com.omnifit.action.TIMER_REFRESH"
        const val ACTION_MINUS_15 = "com.omnifit.action.TIMER_MINUS_15"
        const val ACTION_PLUS_15 = "com.omnifit.action.TIMER_PLUS_15"
        const val ACTION_SKIP = "com.omnifit.action.TIMER_SKIP"
    }
}
