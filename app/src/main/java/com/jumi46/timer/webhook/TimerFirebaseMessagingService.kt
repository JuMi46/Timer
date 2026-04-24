package com.jumi46.timer.webhook

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TimerFirebaseMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data.isEmpty()) return
        val payload = WebhookPayload.fromMap(message.data)

        scope.launch {
            WebhookHandler.handle(applicationContext, payload, WebhookHandler.Channel.FCM)
        }
    }

    override fun onNewToken(token: String) {
        // Token is read on-demand via FirebaseMessaging.getInstance().token
    }
}

