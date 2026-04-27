package com.jumi46.timer.data.repository

import android.content.Context
import com.jumi46.timer.alarm.AlarmScheduler
import com.jumi46.timer.data.db.AppDatabase
import com.jumi46.timer.data.db.TimerEntity
import com.jumi46.timer.timer.model.TimerItem
import com.jumi46.timer.timer.model.TimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TimerRepository(private val context: Context) {

    private val db = AppDatabase.get(context)
    private val dao = db.timerDao()
    private val scheduler = AlarmScheduler(context)

    val activeTimers: Flow<List<TimerItem>> =
        dao.observeActiveTimers().map { list -> list.map { it.toDomain() } }

    suspend fun createTimer(
        durationMs: Long,
        targetTimeMs: Long,
        label: String = "",
        link: String = "",
        linkText: String = "Open link",
        timerId: String? = null,
        editable: Boolean = true,
    ): TimerItem {
        val id = UUID.randomUUID().toString()
        val assignedTimerId = timerId ?: UUID.randomUUID().toString()
        val entity = TimerEntity(
            id = id,
            timerId = assignedTimerId,
            label = label,
            link = link,
            linkText = linkText,
            targetTimeMs = targetTimeMs,
            originalDurationMs = durationMs,
            state = TimerState.RUNNING.name,
            createdAt = System.currentTimeMillis(),
            editable = editable,
        )
        dao.upsert(entity)
        scheduler.schedule(id, targetTimeMs)
        return entity.toDomain()
    }

    /** Upsert by FCM timerId — creates if not found. */
    suspend fun upsertByTimerId(
        timerId: String,
        targetTimeMs: Long,
        durationMs: Long,
        label: String,
        link: String,
        linkText: String,
    ) {
        val existing = dao.getByTimerId(timerId)
        if (existing != null) {
            val updated = existing.copy(
                targetTimeMs = targetTimeMs,
                originalDurationMs = durationMs,
                label = label,
                link = link,
                linkText = linkText,
                state = TimerState.RUNNING.name,
                editable = false,
            )
            dao.upsert(updated)
            scheduler.cancel(existing.id)
            scheduler.schedule(existing.id, targetTimeMs)
        } else {
            createTimer(
                durationMs = durationMs,
                targetTimeMs = targetTimeMs,
                label = label,
                link = link,
                linkText = linkText,
                timerId = timerId,
                editable = false,
            )
        }
    }

    suspend fun deleteByTimerId(timerId: String) {
        val entity = dao.getByTimerId(timerId) ?: return
        scheduler.cancel(entity.id)
        if (entity.state == TimerState.RINGING.name) {
            // Cancel ringing notification and mark as finished
            com.jumi46.timer.notification.NotificationHelper.cancelRinging(context, timerId)
            dao.updateState(entity.id, TimerState.FINISHED.name)
        }
        com.jumi46.timer.notification.NotificationHelper.cancelCountdown(context, entity.id)
        dao.deleteByTimerId(timerId)
    }

    suspend fun adjustTimer(id: String, deltaMs: Long) {
        val entity = dao.getById(id) ?: return
        val newTarget = (entity.targetTimeMs + deltaMs).coerceAtLeast(System.currentTimeMillis() + 1_000)
        dao.updateTargetTime(id, newTarget)
        scheduler.cancel(id)
        scheduler.schedule(id, newTarget)
    }

    suspend fun markRinging(id: String) {
        dao.updateState(id, TimerState.RINGING.name)
    }

    suspend fun dismissTimer(id: String) {
        dao.updateState(id, TimerState.FINISHED.name)
        scheduler.cancel(id)
        dao.purgeFinished()
    }

    suspend fun deleteTimer(id: String) {
        scheduler.cancel(id)
        com.jumi46.timer.notification.NotificationHelper.cancelCountdown(context, id)
        dao.deleteById(id)
    }

    suspend fun updateMetadata(id: String, label: String, link: String, linkText: String) {
        dao.updateMetadata(id, label, link, linkText)
    }

    suspend fun getActiveTimers(): List<TimerItem> =
        dao.getActiveTimers().map { it.toDomain() }

    suspend fun pauseTimer(id: String) {
        val entity = dao.getById(id) ?: return
        if (entity.state != TimerState.RUNNING.name) return
        val remaining = (entity.targetTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        scheduler.cancel(id)
        dao.pauseTimer(id, TimerState.PAUSED.name, remaining)
    }

    suspend fun resumeTimer(id: String) {
        val entity = dao.getById(id) ?: return
        if (entity.state != TimerState.PAUSED.name) return
        val now = System.currentTimeMillis()
        val pausedMs = entity.pausedRemainingMs ?: return
        val newTarget = now + pausedMs
        dao.resumeTimer(id, TimerState.RUNNING.name, newTarget)
        scheduler.schedule(id, newTarget)
    }

    private fun TimerEntity.toDomain() = TimerItem(
        id = id,
        timerId = timerId,
        label = label,
        link = link,
        linkText = linkText,
        targetTimeMs = targetTimeMs,
        originalDurationMs = originalDurationMs,
        state = TimerState.valueOf(state),
        createdAt = createdAt,
        pausedRemainingMs = pausedRemainingMs,
        editable = editable,
    )
}
