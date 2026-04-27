package com.jumi46.timer.alarm.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.jumi46.timer.alarm.AlarmScheduler
import com.jumi46.timer.data.prefs.SettingsDataStore
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.notification.NotificationHelper
import com.jumi46.timer.ui.theme.TimerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmRingingActivity : ComponentActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var ringtone: android.media.Ringtone? = null
    private var vibrator: Vibrator? = null
    private val autoStopHandler = Handler(Looper.getMainLooper())
    private lateinit var repo: TimerRepository
    private lateinit var settingsStore: SettingsDataStore

    private var currentTimerId: String? = null

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val id = intent.getStringExtra("timer_id") ?: return
            if (id == currentTimerId) dismiss(id)
        }
    }

    private suspend fun getReplacedLink(link: String): String {
        val settings = settingsStore.settings.first()
        return if (settings.replaceLocalhostInLinks && settings.localhostReplacement.isNotBlank()) {
            link.replace("localhost", settings.localhostReplacement, ignoreCase = true)
        } else link
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = TimerRepository(this)
        settingsStore = SettingsDataStore(this)

        val timerId = intent.getStringExtra(AlarmScheduler.EXTRA_TIMER_ID) ?: run {
            finish(); return
        }
        currentTimerId = timerId

        var dismissedByUser = false

        ContextCompat.registerReceiver(
            this, dismissReceiver, IntentFilter("com.jumi46.timer.ACTION_DISMISS"),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        scope.launch {
            val settings = settingsStore.settings.first()
            val timers = repo.getActiveTimers()
            val timer = timers.firstOrNull { it.id == timerId }

            // Start ringtone
            val ringtoneUri: Uri = if (settings.ringtoneUri.isNotBlank()) {
                Uri.parse(settings.ringtoneUri)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
            ringtone = RingtoneManager.getRingtone(this@AlarmRingingActivity, ringtoneUri)?.also {
                it.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                if (settings.gradualVolumeEnabled) {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)
                    graduallyIncreaseVolume(audio, settings.autoStopMinutes)
                }
                it.play()
            }

            // Vibration
            if (settings.vibrationEnabled) {
                vibrator = (getSystemService(VibratorManager::class.java).defaultVibrator).also { v ->
                    v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 500), 0))
                }
            }

            // Auto-stop after configured minutes
            val autoStopMs = settings.autoStopMinutes * 60 * 1000L
            autoStopHandler.postDelayed({ dismiss(timerId) }, autoStopMs)

            // Update UI
            runOnUiThread {
                setContent {
                    var localDismissed by remember { mutableStateOf(false) }
                    TimerTheme {
                        if (!localDismissed) {
                            AlarmRingingScreen(
                                label = timer?.label ?: "Timer",
                                link = timer?.link ?: "",
                                linkText = timer?.linkText ?: "Open link",
                                onDismiss = {
                                    localDismissed = true
                                    dismissedByUser = true
                                    dismiss(timerId)
                                },
                                onOpenLink = { link ->
                                    scope.launch {
                                        val replaced = getReplacedLink(link)
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(replaced)))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun graduallyIncreaseVolume(audio: AudioManager, durationMinutes: Int) {
        val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val steps = 20
        val stepDelayMs = (durationMinutes * 60 * 1000L) / steps
        var step = 0
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                if (step <= steps) {
                    val vol = (maxVolume * step / steps).coerceIn(0, maxVolume)
                    audio.setStreamVolume(AudioManager.STREAM_ALARM, vol, 0)
                    step++
                    handler.postDelayed(this, stepDelayMs)
                }
            }
        }
        handler.post(runnable)
    }

    private fun dismiss(timerId: String) {
        stopRinging()
        autoStopHandler.removeCallbacksAndMessages(null)
        NotificationHelper.cancelRinging(applicationContext, timerId)
        scope.launch {
            repo.dismissTimer(timerId)
        }
        // Add a short delay before finish to allow Toast and notification cancel to process
        Handler(Looper.getMainLooper()).postDelayed({ finish() }, 350)
    }

    private fun stopRinging() {
        ringtone?.stop()
        ringtone = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        stopRinging()
        autoStopHandler.removeCallbacksAndMessages(null)
        scope.launch { /* no-op */ }
        runCatching { unregisterReceiver(dismissReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun AlarmRingingScreen(
    label: String,
    link: String,
    linkText: String,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text(
                text = "⏰",
                fontSize = 72.sp,
            )
            Text(
                text = label.ifBlank { "Timer complete!" },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            if (link.isNotBlank()) {
                OutlinedButton(onClick = { onOpenLink(link) }) {
                    Text(linkText.ifBlank { "Open link" })
                }
            }
            Button(
                onClick = {
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                )
            ) {
                Text("Dismiss", fontSize = 18.sp)
            }
        }
    }
}

