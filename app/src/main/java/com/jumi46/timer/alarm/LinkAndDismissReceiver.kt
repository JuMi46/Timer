package com.jumi46.timer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.jumi46.timer.data.repository.TimerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.net.toUri

class LinkAndDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timerId = intent.getStringExtra("timer_id") ?: return
        val link = intent.getStringExtra("link") ?: return
        // Dismiss the timer
        CoroutineScope(Dispatchers.IO).launch {
            TimerRepository(context).dismissTimer(timerId)
        }
        // Open the link in the browser
        val browserIntent = Intent(Intent.ACTION_VIEW, link.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    }
}


