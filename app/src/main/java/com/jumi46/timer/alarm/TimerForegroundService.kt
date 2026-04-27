package com.jumi46.timer.alarm
import androidx.core.net.toUri

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.notification.NotificationChannels
import com.jumi46.timer.notification.NotificationHelper
import android.app.PendingIntent
import com.jumi46.timer.timer.model.TimerState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

/**
 * Foreground service that keeps an ongoing notification showing countdown time
 * for all active timers. Starts when any timer is running; stops itself when none remain.
 */

/**
 * Foreground service that keeps an ongoing notification showing countdown time
 * for all active timers. Starts when any timer is running; stops itself when none remain.
 * Ensures only one coroutine collector is active at a time.
 */
class TimerForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: TimerRepository
    private var collectorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        Log.d("TimerForegroundService", "onCreate")
        repo = TimerRepository(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("TimerForegroundService", "onStartCommand: startId=$startId, intent=$intent")
        // Cancel any previous collector to avoid multiple collectors
        collectorJob?.cancel()
        // Synchronously check if there are any running timers
        val initialTimers = runBlocking { repo.getActiveTimers() }
        val hasTimer = initialTimers.any { it.state == TimerState.RUNNING || it.state == TimerState.RINGING }
        if (!hasTimer) {
            stopSelf()
            return START_NOT_STICKY
        }
        collectorJob = scope.launch {
            repo.activeTimers.collectLatest { timers ->
                val running = timers.filter {
                    it.state == TimerState.RUNNING || it.state == TimerState.RINGING
                }
                if (running.isEmpty()) {
                    Log.d("TimerForegroundService", "No running timers, stopping service.")
                    stopSelf()
                    return@collectLatest
                }
                NotificationHelper.postIndividualCountdowns(this@TimerForegroundService, running)
                // If only one timer, update the foreground notification
                if (running.size == 1) {
                    val timer = running[0]
                    val openAppIntent = PendingIntent.getActivity(
                        this@TimerForegroundService, timer.id.hashCode(),
                        Intent(this@TimerForegroundService, com.jumi46.timer.MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    )
                    // Read settings synchronously for localhost replacement
                    val settings = com.jumi46.timer.data.prefs.SettingsDataStore(this@TimerForegroundService).settings
                        .runBlockingGet()
                    val builder = NotificationCompat.Builder(this@TimerForegroundService, NotificationChannels.CHANNEL_COUNTDOWN)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .setSilent(true)
                        .setContentIntent(openAppIntent)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setWhen(System.currentTimeMillis() + timer.remainingMs)
                        .setUsesChronometer(true)
                        .setChronometerCountDown(true)
                        .setShowWhen(true)
                        .setContentTitle(" ")
                        .setContentText(timer.label.ifBlank { "Timer" })

                    if (timer.link.isNotBlank()) {
                        var url = timer.link
                        if (settings.replaceLocalhostInLinks && settings.localhostReplacement.isNotBlank()) {
                            url = url.replace("localhost", settings.localhostReplacement, ignoreCase = true)
                        }
                        val linkIntent = PendingIntent.getActivity(
                            this@TimerForegroundService, timer.id.hashCode() + 1000,
                            Intent(Intent.ACTION_VIEW, url.toUri()),
                            PendingIntent.FLAG_IMMUTABLE,
                        )
                        builder.addAction(android.R.drawable.ic_menu_view, timer.linkText.ifBlank { settings.linkButtonText }, linkIntent)
                    }

                    startForeground(NotificationChannels.ONGOING_NOTIFICATION_ID, builder.build())
                } else {
                    // Cancel the foreground notification if there are multiple timers
                    stopForeground(STOP_FOREGROUND_DETACH)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Log.d("TimerForegroundService", "onDestroy")
        collectorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }


    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        /**
         * Starts or updates the foreground service for timer notifications.
         */
        fun startOrUpdate(context: Context) {
            context.startForegroundService(Intent(context, TimerForegroundService::class.java))
        }
    }
}

// Helper to synchronously get the first value from a Flow (for settings)
private fun <T> kotlinx.coroutines.flow.Flow<T>.runBlockingGet(): T =
    kotlinx.coroutines.runBlocking { first() }

