package com.jumi46.timer.webhook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class IntentReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WEBHOOK) return

        val dataMap = buildMap {
            // Accept the same payload keys as FCM data payloads.
            intent.getStringExtra("action")?.takeIf { it.isNotBlank() }?.let { put("action", it) }
            intent.getStringExtra("timerId")?.takeIf { it.isNotBlank() }?.let { put("timerId", it) }
            intent.getStringExtra("completeTime")?.takeIf { it.isNotBlank() }?.let { put("completeTime", it) }
            intent.getStringExtra("message")?.takeIf { it.isNotBlank() }?.let { put("message", it) }
            intent.getStringExtra("link")?.takeIf { it.isNotBlank() }?.let { put("link", it) }
            intent.getStringExtra("linkText")?.takeIf { it.isNotBlank() }?.let { put("linkText", it) }
            intent.getStringExtra("signature")?.takeIf { it.isNotBlank() }?.let { put("signature", it) }
            intent.getStringExtra("nonce")?.takeIf { it.isNotBlank() }?.let { put("nonce", it) }

            if (intent.hasExtra("length")) {
                val raw = intent.getStringExtra("length") ?: intent.getLongExtra("length", Long.MIN_VALUE).toString()
                if (raw.isNotBlank() && raw != Long.MIN_VALUE.toString()) put("length", raw)
            }
            if (intent.hasExtra("completeTimeInMs")) {
                val raw = intent.getStringExtra("completeTimeInMs")
                    ?: intent.getLongExtra("completeTimeInMs", Long.MIN_VALUE).toString()
                if (raw.isNotBlank() && raw != Long.MIN_VALUE.toString()) put("completeTimeInMs", raw)
            }
            if (intent.hasExtra("timestamp")) {
                val raw = intent.getStringExtra("timestamp")
                    ?: intent.getLongExtra("timestamp", Long.MIN_VALUE).toString()
                if (raw.isNotBlank() && raw != Long.MIN_VALUE.toString()) put("timestamp", raw)
            }
        }

        if (dataMap.isEmpty()) return
        val payload = WebhookPayload.fromMap(dataMap)

        val pendingResult = goAsync()
        scope.launch {
            try {
                WebhookHandler.handle(context, payload, WebhookHandler.Channel.INTENT)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_WEBHOOK = "com.jumi46.timer.ACTION_WEBHOOK"
    }
}


