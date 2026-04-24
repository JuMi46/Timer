package com.jumi46.timer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timerId = intent.getStringExtra("timer_id") ?: return
        Toast.makeText(context, "DismissReceiver triggered for $timerId", Toast.LENGTH_SHORT).show()
        NotificationHelper.cancelRinging(context, timerId)
        // Also dismiss the timer in the database
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            TimerRepository(context).dismissTimer(timerId)
        }
    }
}
