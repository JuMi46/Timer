package com.jumi46.timer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jumi46.timer.alarm.AlarmScheduler
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.timer.model.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Reschedules all active timer alarms after device reboot. */
class BootReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.LOCKED_BOOT_COMPLETED") return

        val pending = goAsync()
        scope.launch {
            try {
                val repo = TimerRepository(context)
                val scheduler = AlarmScheduler(context)
                val now = System.currentTimeMillis()
                repo.getActiveTimers().forEach { timer ->
                    if (timer.state == TimerState.RUNNING) {
                        if (timer.targetTimeMs > now) {
                            scheduler.schedule(timer.id, timer.targetTimeMs)
                        } else {
                            // Already past — fire immediately
                            scheduler.schedule(timer.id, now + 100)
                        }
                    }
                }
                TimerForegroundService.startOrUpdate(context)
            } finally {
                pending.finish()
            }
        }
    }
}

