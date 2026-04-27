package com.jumi46.timer.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jumi46.timer.alarm.TimerForegroundService
import com.jumi46.timer.data.prefs.SettingsDataStore
import com.jumi46.timer.data.repository.TimerRepository
import com.jumi46.timer.timer.model.TimerItem
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TimerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TimerRepository(app)
    private val settingsStore = SettingsDataStore(app)

    val timers: StateFlow<List<TimerItem>> =
        repo.activeTimers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adjustStepSeconds: StateFlow<Int> =
        settingsStore.settings.map { it.adjustStepSeconds }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 30)

    private val linkButtonText: StateFlow<String> =
        settingsStore.settings.map { it.linkButtonText }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Open link")

    // Expose last timer value flows
    val lastTimerHours = settingsStore.lastTimerHours.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val lastTimerMinutes = settingsStore.lastTimerMinutes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 5)
    val lastTimerSeconds = settingsStore.lastTimerSeconds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun addTimer(
        hours: Int, minutes: Int, seconds: Int,
        label: String = "", link: String = "", linkText: String? = null,
    ) {
        val durationMs = ((hours * 3600L) + (minutes * 60L) + seconds) * 1_000
        if (durationMs <= 0) return
        val targetMs = System.currentTimeMillis() + durationMs
        val defaultLinkText = if (linkText.isNullOrBlank()) linkButtonText.value else linkText
        viewModelScope.launch {
            repo.createTimer(
                durationMs = durationMs,
                targetTimeMs = targetMs,
                label = label,
                link = link,
                linkText = defaultLinkText,
            )
            TimerForegroundService.startOrUpdate(getApplication())
        }
    }

    fun adjustTimer(timerId: String, add: Boolean) {
        viewModelScope.launch {
            val stepMs = (adjustStepSeconds.value * 1_000L) * (if (add) 1 else -1)
            repo.adjustTimer(timerId, stepMs)
        }
    }

    fun dismissTimer(timerId: String) {
        viewModelScope.launch {
            repo.dismissTimer(timerId)
        }
    }

    fun deleteTimer(timerId: String) {
        viewModelScope.launch {
            repo.deleteTimer(timerId)
        }
    }

    fun updateMetadata(timerId: String, label: String, link: String, linkText: String) {
        viewModelScope.launch {
            repo.updateMetadata(timerId, label, link, linkText)
        }
    }

    fun pauseTimer(timerId: String) {
        viewModelScope.launch {
            repo.pauseTimer(timerId)
        }
    }

    fun resumeTimer(timerId: String) {
        viewModelScope.launch {
            repo.resumeTimer(timerId)
            TimerForegroundService.startOrUpdate(getApplication())
        }
    }

    // Save last timer values
    fun saveLastTimerValues(hours: Int, minutes: Int, seconds: Int) {
        viewModelScope.launch {
            settingsStore.setLastTimerValues(hours, minutes, seconds)
        }
    }
}
