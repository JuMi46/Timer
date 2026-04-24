package com.jumi46.timer.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {

    // v2 channel uses IMPORTANCE_DEFAULT so it appears on the lockscreen.
    const val CHANNEL_COUNTDOWN = "timer_countdown_v2"
    const val CHANNEL_RINGING   = "timer_ringing"
    const val ONGOING_NOTIFICATION_ID = 1001

    fun createAll(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_COUNTDOWN,
                "Active Timers",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Shows live countdown for running timers"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)     // silent — no alert sound on updates
                enableVibration(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RINGING,
                "Timer Alarm",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Fires when a timer completes"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }
}

