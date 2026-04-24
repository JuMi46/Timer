package com.jumi46.timer.webhook

import android.content.Context
import android.util.Log
import com.jumi46.timer.alarm.TimerForegroundService
import com.jumi46.timer.data.db.AppDatabase
import com.jumi46.timer.data.db.NonceEntity
import com.jumi46.timer.data.prefs.SettingsDataStore
import com.jumi46.timer.data.repository.TimerRepository
import kotlinx.coroutines.flow.first
import kotlin.math.abs

object WebhookHandler {

    private const val TAG = "TimerWebhook"

    enum class Channel { FCM, INTENT }

    suspend fun handle(context: Context, payload: WebhookPayload, channel: Channel) {
        Log.d(TAG, "handle() channel=$channel action=${payload.action} timerId=${payload.timerId}")
        val appContext = context.applicationContext
        val settings = SettingsDataStore(appContext).settings.first()

        // Per-channel allowlist controlled by user settings
        when (channel) {
            Channel.FCM    -> if (!settings.fcmEnabled)    { Log.w(TAG, "FCM channel disabled"); return }
            Channel.INTENT -> if (!settings.intentEnabled) { Log.w(TAG, "Intent channel disabled"); return }
        }

        // Verify signature when enabled
        if (settings.signatureEnabled) {
            if (settings.sharedSecret.isBlank()) { Log.w(TAG, "Signature enabled but sharedSecret blank"); return }
            if (!SignatureVerifier.verify(settings.sharedSecret, payload)) { Log.w(TAG, "Signature verification failed"); return }

            // Replay protection: check timestamp window + nonce uniqueness
            val now = System.currentTimeMillis()
            val windowMs = settings.replayWindowMinutes * 60 * 1000L
            if (abs(now - payload.timestamp) > windowMs) { Log.w(TAG, "Timestamp outside replay window now=$now ts=${payload.timestamp} windowMs=$windowMs"); return }
            if (payload.nonce.isBlank()) { Log.w(TAG, "Nonce blank"); return }

            val nonceDao = AppDatabase.get(appContext).nonceDao()
            // Prefix by channel to avoid accidental collisions across ingress methods
            val nonceKey = "${channel.name}:${payload.nonce}"
            val inserted = nonceDao.insert(NonceEntity(nonceKey, payload.timestamp))
            if (inserted == -1L) { Log.w(TAG, "Nonce replay detected: $nonceKey"); return }
            nonceDao.deleteExpired(now - windowMs)
        } else {
            Log.d(TAG, "Signature verification disabled, skipping")
        }

        val repo = TimerRepository(appContext)
        when (payload.action.lowercase()) {
            "delete" -> {
                Log.d(TAG, "delete timerId=${payload.timerId}")
                payload.timerId?.let { repo.deleteByTimerId(it) }
            }
            "create", "update" -> {
                val targetMs = payload.resolvedTargetMs()
                Log.d(TAG, "create/update targetMs=$targetMs now=${System.currentTimeMillis()}")
                if (targetMs == null) { Log.w(TAG, "resolvedTargetMs is null — no time source provided"); return }
                if (targetMs < System.currentTimeMillis()) { Log.w(TAG, "targetMs is in the past: $targetMs"); return }

                val durationMs = when {
                    payload.completeTimeInMs != null -> payload.completeTimeInMs - System.currentTimeMillis()
                    payload.length != null -> payload.length * 1_000
                    else -> targetMs - System.currentTimeMillis()
                }.coerceAtLeast(0L)

                Log.d(TAG, "durationMs=$durationMs timerId=${payload.timerId}")

                val resolvedLinkText = if (payload.linkText.isNullOrBlank()) settings.linkButtonText else payload.linkText

                if (payload.timerId != null) {
                    repo.upsertByTimerId(
                        timerId = payload.timerId,
                        targetTimeMs = targetMs,
                        durationMs = durationMs,
                        label = payload.message,
                        link = payload.link,
                        linkText = resolvedLinkText,
                    )
                } else {
                    repo.createTimer(
                        durationMs = durationMs,
                        targetTimeMs = targetMs,
                        label = payload.message,
                        link = payload.link,
                        linkText = resolvedLinkText,
                        timerId = null,
                    )
                }
                Log.d(TAG, "Timer saved, starting service")
                TimerForegroundService.startOrUpdate(appContext)
            }
            else -> Log.w(TAG, "Unknown action: ${payload.action}")
        }
    }
}
