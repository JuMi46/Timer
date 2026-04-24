package com.jumi46.timer.webhook

import android.annotation.SuppressLint

/**
 * Maps directly from FCM data message fields.
 * Completion time precedence: completeTimeInMs > completeTime > (now + length*1000)
 */
data class WebhookPayload(
    val action: String,              // "create" | "update" | "delete"
    val timerId: String?,
    val length: Long?,               // seconds
    val completeTime: String?,       // ISO-8601 datetime string
    val completeTimeInMs: Long?,     // epoch ms — highest priority
    val message: String,
    val link: String,
    val linkText: String?,
    val signature: String,
    val timestamp: Long,             // epoch ms, for replay protection
    val nonce: String,               // random UUID, for replay protection
) {
    /** Resolves the completion epoch ms using priority: completeTimeInMs > completeTime > length. */
    @SuppressLint("NewApi")   // minSdk=31, java.time requires API 26
    fun resolvedTargetMs(): Long? {
        completeTimeInMs?.let { if (it > 0) return it }
        completeTime?.let {
            runCatching {
                java.time.Instant.parse(it).toEpochMilli()
            }.getOrNull()?.let { ms -> return ms }
        }
        length?.let { if (it > 0) return System.currentTimeMillis() + it * 1_000 }
        return null
    }

    companion object {
        fun fromMap(data: Map<String, String>): WebhookPayload = WebhookPayload(
            action          = data["action"] ?: "create",
            timerId         = data["timerId"]?.takeIf { it.isNotBlank() },
            length          = data["length"]?.toLongOrNull(),
            completeTime    = data["completeTime"]?.takeIf { it.isNotBlank() },
            completeTimeInMs = data["completeTimeInMs"]?.toLongOrNull(),
            message         = data["message"] ?: "",
            link            = data["link"] ?: "",
            linkText        = data["linkText"]?.takeIf { it.isNotBlank() },
            signature       = data["signature"] ?: "",
            timestamp       = data["timestamp"]?.toLongOrNull() ?: 0L,
            nonce           = data["nonce"] ?: "",
        )
    }
}



