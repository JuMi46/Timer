package com.jumi46.timer.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {

    @Query("SELECT * FROM timers WHERE state != 'FINISHED' ORDER BY createdAt ASC")
    fun observeActiveTimers(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers WHERE state = 'RUNNING' OR state = 'RINGING'")
    suspend fun getActiveTimers(): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TimerEntity?

    @Query("SELECT * FROM timers WHERE timerId = :timerId LIMIT 1")
    suspend fun getByTimerId(timerId: String): TimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(timer: TimerEntity)

    @Query("UPDATE timers SET targetTimeMs = :targetMs WHERE id = :id")
    suspend fun updateTargetTime(id: String, targetMs: Long)

    @Query("UPDATE timers SET state = :state WHERE id = :id")
    suspend fun updateState(id: String, state: String)

    @Query("UPDATE timers SET label = :label, link = :link, linkText = :linkText WHERE id = :id")
    suspend fun updateMetadata(id: String, label: String, link: String, linkText: String)

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM timers WHERE timerId = :timerId")
    suspend fun deleteByTimerId(timerId: String)

    @Query("DELETE FROM timers WHERE state = 'FINISHED'")
    suspend fun purgeFinished()

    @Query("UPDATE timers SET state = :state, pausedRemainingMs = :pausedMs WHERE id = :id")
    suspend fun pauseTimer(id: String, state: String, pausedMs: Long)

    @Query("UPDATE timers SET state = :state, targetTimeMs = :targetMs, pausedRemainingMs = NULL WHERE id = :id")
    suspend fun resumeTimer(id: String, state: String, targetMs: Long)
}
