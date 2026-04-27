package com.jumi46.timer.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey val id: String,
    val timerId: String?,
    val label: String,
    val link: String,
    val linkText: String,
    val targetTimeMs: Long,
    val originalDurationMs: Long,
    val state: String,   // TimerState name
    val createdAt: Long,
    val pausedRemainingMs: Long? = null, // new field for pause support
    val editable: Boolean = true // new field, default true for in-app timers
)

