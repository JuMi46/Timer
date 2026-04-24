package com.jumi46.timer.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.jumi46.timer.data.prefs.SettingsDataStore
import com.jumi46.timer.settings.model.AppSettings
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SettingsDataStore(app)

    val settings: StateFlow<AppSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _fcmToken = MutableStateFlow<String?>(null)
    val fcmToken: StateFlow<String?> = _fcmToken.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                _fcmToken.value = FirebaseMessaging.getInstance().token.await()
            }
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            store.update { transform(it) }
        }
    }

    fun refreshToken() {
        viewModelScope.launch {
            runCatching {
                _fcmToken.value = FirebaseMessaging.getInstance().token.await()
            }
        }
    }
}

