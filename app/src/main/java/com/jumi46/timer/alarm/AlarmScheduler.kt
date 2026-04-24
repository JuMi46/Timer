package com.jumi46.timer.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(timerId: String, triggerAtMs: Long) {
        val intent = alarmIntent(timerId)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, intent)
    }

    fun cancel(timerId: String) {
        alarmManager.cancel(alarmIntent(timerId))
    }

    private fun alarmIntent(timerId: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TIMER_FIRE
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getBroadcast(
            context,
            timerId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_TIMER_FIRE = "com.jumi46.timer.ACTION_TIMER_FIRE"
        const val EXTRA_TIMER_ID = "timer_id"
    }
}

