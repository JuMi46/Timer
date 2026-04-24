package com.jumi46.timer.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Persisted nonce store for webhook replay-attack protection. */
@Entity(tableName = "nonces")
data class NonceEntity(
    @PrimaryKey val nonce: String,
    val timestampMs: Long,
)

