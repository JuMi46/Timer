package com.jumi46.timer.timer.model

data class TimerItem(
    val id: String,
    val timerId: String?,
    val label: String,
    val link: String,
    val linkText: String,
    val targetTimeMs: Long,
    val originalDurationMs: Long,
    val state: TimerState,
    val createdAt: Long,
    val pausedRemainingMs: Long? = null,
    val editable: Boolean = true,
) {
    val remainingMs: Long get() = when {
        state == TimerState.PAUSED && pausedRemainingMs != null -> pausedRemainingMs
        else -> (targetTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
    }
    val isActive: Boolean get() = state == TimerState.RUNNING
    val isRinging: Boolean get() = state == TimerState.RINGING
}

enum class TimerState { RUNNING, PAUSED, RINGING, FINISHED }
