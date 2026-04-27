package com.jumi46.timer.alarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jumi46.timer.alarm.ui.AlarmRingingActivity
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_TIMER_FIRE) return
        val timerId = intent.getStringExtra(AlarmScheduler.EXTRA_TIMER_ID) ?: return

        val pending = goAsync()
        scope.launch {
            try {
                val repo = TimerRepository(context)
                repo.markRinging(timerId)

                // Retrieve metadata for the notification
                val timers = repo.getActiveTimers()
                val timer = timers.firstOrNull { it.id == timerId }

                // Show full-screen intent + notification
                val fullScreenIntent = Intent(context, AlarmRingingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(AlarmScheduler.EXTRA_TIMER_ID, timerId)
                }
                val fullScreenPendingIntent = PendingIntent.getActivity(
                    context, timerId.hashCode(), fullScreenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                NotificationHelper.postRinging(
                    context = context,
                    timerId = timerId,
                    label = timer?.label ?: "",
                    link = timer?.link ?: "",
                    linkText = timer?.linkText ?: "Open link",
                    fullScreenPendingIntent = fullScreenPendingIntent,
                )

                // Start foreground service so ringing survives
                TimerForegroundService.startOrUpdate(context)
            } finally {
                pending.finish()
            }
        }
    }
}

