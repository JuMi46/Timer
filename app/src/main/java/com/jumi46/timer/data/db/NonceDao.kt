package com.jumi46.timer.data.db

import androidx.room.*

@Dao
interface NonceDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(nonce: NonceEntity): Long  // returns -1 if nonce already exists

    @Query("DELETE FROM nonces WHERE timestampMs < :cutoffMs")
    suspend fun deleteExpired(cutoffMs: Long)
}

