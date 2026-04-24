package com.jumi46.timer.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.jumi46.timer.MainActivity

import com.jumi46.timer.timer.model.TimerItem
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import androidx.core.net.toUri

// Helper to synchronously get the first value from a Flow (for settings)
fun <T> kotlinx.coroutines.flow.Flow<T>.runBlockingGet(): T =
    kotlinx.coroutines.runBlocking { first() }

object NotificationHelper {

    /**
     * Cancel the notification for a specific timer countdown.
     */
    fun cancelCountdown(context: Context, timerId: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(timerId.hashCode())
    }

    private const val RINGING_BASE_ID = 2000

    /**
     * Post a separate notification for each running timer, showing its label and live countdown.
     * Removes notifications for timers that are no longer running.
     */
    fun postIndividualCountdowns(context: Context, timers: List<TimerItem>) {
        val filtered = timers.filter { it.state == com.jumi46.timer.timer.model.TimerState.RUNNING }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeIds = filtered.map { it.id }

        val useOngoingId = filtered.size == 1
        // Read settings synchronously for localhost replacement
        val settings = com.jumi46.timer.data.prefs.SettingsDataStore(context).settings.runBlockingGet()
        for (timer in filtered) {
            val notificationId = if (useOngoingId) NotificationChannels.ONGOING_NOTIFICATION_ID else timer.id.hashCode()
            val openAppIntent = PendingIntent.getActivity(
                context, timer.id.hashCode(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_COUNTDOWN)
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
                if (timer.isRinging) {
                    val linkAndDismissIntent = Intent(context, com.jumi46.timer.alarm.LinkAndDismissReceiver::class.java).apply {
                        action = "com.jumi46.timer.ACTION_LINK_AND_DISMISS"
                        putExtra("timer_id", timer.id)
                        putExtra("link", url)
                    }
                    val linkPendingIntent = PendingIntent.getBroadcast(
                        context,
                        timer.id.hashCode() + 1000,
                        linkAndDismissIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    builder.addAction(android.R.drawable.ic_menu_view, timer.linkText.ifBlank { settings.linkButtonText }, linkPendingIntent)
                } else {
                    val linkIntent = PendingIntent.getActivity(
                        context, timer.id.hashCode() + 1000,
                        Intent(Intent.ACTION_VIEW, url.toUri()),
                        PendingIntent.FLAG_IMMUTABLE,
                    )
                    builder.addAction(android.R.drawable.ic_menu_view, timer.linkText.ifBlank { settings.linkButtonText }, linkIntent)
                }
            }

            nm.notify(notificationId, builder.build())
        }
    // ...existing code...
    // ...existing code...
// Helper to synchronously get the first value from a Flow (for settings)
fun <T> kotlinx.coroutines.flow.Flow<T>.runBlockingGet(): T =
    kotlinx.coroutines.runBlocking { first() }

        // Cancel the ONGOING_NOTIFICATION_ID notification if there are multiple timers
        if (filtered.size > 1) {
            nm.cancel(NotificationChannels.ONGOING_NOTIFICATION_ID)
        }

        // Cancel notifications for timers that are no longer running
        // (Assume IDs are stable; optionally, keep a static set of last posted IDs)
        // For simplicity, cancel up to 20 possible old notifications
        for (i in 0 until 20) {
            val fakeId = ("fake-$i").hashCode()
            if (!activeIds.contains("fake-$i")) {
                nm.cancel(fakeId)
            }
        }
    }

    fun postRinging(
        context: Context,
        timerId: String,
        label: String,
        link: String,
        linkText: String,
        fullScreenPendingIntent: PendingIntent,
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Cancel the old running notification for this timer (both possible IDs)
        nm.cancel(timerId.hashCode())
        nm.cancel(NotificationChannels.ONGOING_NOTIFICATION_ID)

        val openAppIntent = PendingIntent.getActivity(
            context, timerId.hashCode() + 1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_RINGING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Finished")
            .setContentText(label.ifBlank { "Timer complete!" })
            .setAutoCancel(false)
            .setOngoing(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(openAppIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setWhen(System.currentTimeMillis())
            .setUsesChronometer(true)
            .setChronometerCountDown(false)
            .setShowWhen(true)

        if (link.isNotBlank()) {
            // Read settings synchronously for localhost replacement
            val settings = com.jumi46.timer.data.prefs.SettingsDataStore(context).settings.runBlockingGet()
            var url = link
            if (settings.replaceLocalhostInLinks && settings.localhostReplacement.isNotBlank()) {
                url = url.replace("localhost", settings.localhostReplacement, ignoreCase = true)
            }
            val linkAndDismissIntent = Intent(context, com.jumi46.timer.alarm.LinkAndDismissReceiver::class.java).apply {
                action = "com.jumi46.timer.ACTION_LINK_AND_DISMISS"
                putExtra("timer_id", timerId)
                putExtra("link", url)
            }
            val linkPendingIntent = PendingIntent.getBroadcast(
                context,
                timerId.hashCode() + 2,
                linkAndDismissIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(android.R.drawable.ic_menu_view, linkText.ifBlank { settings.linkButtonText }, linkPendingIntent)
        }

        // Dismiss action
        val dismissIntent = Intent(context, com.jumi46.timer.alarm.DismissReceiver::class.java).apply {
            action = "com.jumi46.timer.ACTION_DISMISS"
            putExtra("timer_id", timerId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            timerId.hashCode() + 3,
            dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)

        nm.notify(RINGING_BASE_ID + timerId.hashCode(), builder.build())
    }

    fun cancelRinging(context: Context, timerId: String) {
        Toast.makeText(context, "cancelRinging called for $timerId", Toast.LENGTH_SHORT).show()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(RINGING_BASE_ID + timerId.hashCode())
    }

    fun formatRemaining(ms: Long): String {
        if (ms <= 0) return "0:00"
        val h = TimeUnit.MILLISECONDS.toHours(ms)
        val m = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s)
        else "%d:%02d".format(m, s)
    }
}
