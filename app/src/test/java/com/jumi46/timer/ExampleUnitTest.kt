package com.jumi46.timer

import android.annotation.SuppressLint
import com.jumi46.timer.notification.NotificationHelper
import com.jumi46.timer.webhook.SignatureVerifier
import com.jumi46.timer.webhook.WebhookPayload
import org.junit.Assert.*
import org.junit.Test

class TimerUnitTest {

    // ── Remaining-time formatting ────────────────────────────────────────

    @Test fun format_zero() = assertEquals("0:00", NotificationHelper.formatRemaining(0))
    @Test fun format_seconds() = assertEquals("0:45", NotificationHelper.formatRemaining(45_000))
    @Test fun format_minutes() = assertEquals("5:00", NotificationHelper.formatRemaining(300_000))
    @Test fun format_hours() = assertEquals("1:02:03", NotificationHelper.formatRemaining(3723_000))

    // ── Webhook payload: completion-time precedence ──────────────────────

    @Test
    fun payload_uses_completeTimeInMs_when_all_present() {
        val now = System.currentTimeMillis()
        val p = WebhookPayload(
            action = "create", timerId = "t1",
            length = 60L,
            completeTime = "2040-01-01T00:00:00Z",
            completeTimeInMs = now + 120_000,
            message = "", link = "", linkText = "Open link",
            signature = "", timestamp = now, nonce = "n1",
        )
        assertEquals(now + 120_000, p.resolvedTargetMs())
    }

    @SuppressLint("NewApi") // JVM test — java.time is available on JVM regardless of Android API
    @Test
    fun payload_falls_back_to_completeTime_when_ms_null() {
        val isoMs = java.time.Instant.parse("2040-01-01T00:00:00Z").toEpochMilli()
        val p = WebhookPayload(
            action = "create", timerId = "t1",
            length = 60L,
            completeTime = "2040-01-01T00:00:00Z",
            completeTimeInMs = null,
            message = "", link = "", linkText = "Open link",
            signature = "", timestamp = 0L, nonce = "n2",
        )
        assertEquals(isoMs, p.resolvedTargetMs())
    }

    @Test
    fun payload_falls_back_to_length_when_time_fields_null() {
        val before = System.currentTimeMillis()
        val p = WebhookPayload(
            action = "create", timerId = "t1",
            length = 300L,
            completeTime = null, completeTimeInMs = null,
            message = "", link = "", linkText = "Open link",
            signature = "", timestamp = 0L, nonce = "n3",
        )
        val target = p.resolvedTargetMs()!!
        assertTrue(target >= before + 300_000)
        assertTrue(target <= System.currentTimeMillis() + 300_000 + 100)
    }

    @Test
    fun payload_returns_null_when_nothing_set() {
        val p = WebhookPayload(
            action = "create", timerId = null,
            length = null, completeTime = null, completeTimeInMs = null,
            message = "", link = "", linkText = "Open link",
            signature = "", timestamp = 0L, nonce = "n4",
        )
        assertNull(p.resolvedTargetMs())
    }

    // ── Delete ignores missing timerId ────────────────────────────────────

    @Test
    fun webhook_fromMap_delete_with_no_timerId_has_null_timerId() {
        val p = WebhookPayload.fromMap(mapOf("action" to "delete"))
        assertEquals("delete", p.action)
        assertNull(p.timerId)
    }

    // ── Signature verification ────────────────────────────────────────────

    @Test
    fun signature_matches_computed() {
        val payload = WebhookPayload(
            action = "create", timerId = "abc",
            length = 60L, completeTime = null, completeTimeInMs = 1_000_000L,
            message = "test", link = "https://x.com", linkText = "Open link",
            signature = "", timestamp = 1_700_000_000_000L, nonce = "uuid-123",
        )
        val secret = "my-secret"
        val sig = SignatureVerifier.computeSignature(secret, payload)
        val withSig = payload.copy(signature = sig)
        assertTrue(SignatureVerifier.verify(secret, withSig))
    }

    @Test
    fun signature_fails_on_wrong_secret() {
        val payload = WebhookPayload(
            action = "create", timerId = "abc",
            length = null, completeTime = null, completeTimeInMs = 1_000_000L,
            message = "test", link = "", linkText = "Open link",
            signature = "", timestamp = 1_700_000_000_000L, nonce = "uuid-456",
        )
        val sig = SignatureVerifier.computeSignature("correct-secret", payload)
        val withSig = payload.copy(signature = sig)
        assertFalse(SignatureVerifier.verify("wrong-secret", withSig))
    }

    @Test
    fun signature_fails_on_tampered_payload() {
        val payload = WebhookPayload(
            action = "create", timerId = "abc",
            length = null, completeTime = null, completeTimeInMs = 1_000_000L,
            message = "original", link = "", linkText = "Open link",
            signature = "", timestamp = 1_700_000_000_000L, nonce = "uuid-789",
        )
        val sig = SignatureVerifier.computeSignature("secret", payload)
        val tampered = payload.copy(message = "tampered", signature = sig)
        assertFalse(SignatureVerifier.verify("secret", tampered))
    }
}