package com.jumi46.timer.webhook

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SignatureVerifier {

    private const val ALGORITHM = "HmacSHA256"

    /**
     * Computes HMAC-SHA256 over the canonical string:
     *   "{timestamp}.{nonce}.{action}.{timerId}.{completeTimeInMs}.{length}.{message}.{link}"
     */
    fun computeSignature(secret: String, payload: WebhookPayload): String {
        val canonical = buildString {
            append(payload.timestamp); append('.')
            append(payload.nonce); append('.')
            append(payload.action); append('.')
            append(payload.timerId ?: ""); append('.')
            append(payload.completeTimeInMs ?: ""); append('.')
            append(payload.length ?: ""); append('.')
            append(payload.message); append('.')
            append(payload.link)
        }
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), ALGORITHM))
        return mac.doFinal(canonical.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun verify(secret: String, payload: WebhookPayload): Boolean {
        val expected = computeSignature(secret, payload)
        return constantTimeEquals(expected, payload.signature)
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }

    /** Constant-time comparison to prevent timing attacks. */
    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) result = result or (a[i].code xor b[i].code)
        return result == 0
    }
}

