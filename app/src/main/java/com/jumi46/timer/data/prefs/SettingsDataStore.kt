package com.jumi46.timer.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.jumi46.timer.settings.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("app_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val RINGTONE_URI         = stringPreferencesKey("ringtone_uri")
        val VIBRATION_ENABLED    = booleanPreferencesKey("vibration_enabled")
        val GRADUAL_VOLUME       = booleanPreferencesKey("gradual_volume")
        val AUTO_STOP_MINUTES    = intPreferencesKey("auto_stop_minutes")
        val ADJUST_STEP_SECONDS  = intPreferencesKey("adjust_step_seconds")
        val FCM_ENABLED          = booleanPreferencesKey("fcm_enabled")
        val INTENT_ENABLED       = booleanPreferencesKey("intent_enabled")
        val SHARED_SECRET        = stringPreferencesKey("shared_secret")
        val SIGNATURE_ENABLED    = booleanPreferencesKey("signature_enabled")
        val REPLAY_WINDOW_MINUTES = intPreferencesKey("replay_window_minutes")
        val LINK_BUTTON_TEXT     = stringPreferencesKey("link_button_text")
        val REPLACE_LOCALHOST    = booleanPreferencesKey("replace_localhost_in_links")
        val LOCALHOST_REPLACEMENT = stringPreferencesKey("localhost_replacement")

        // Last used timer values
        val LAST_TIMER_HOURS   = intPreferencesKey("last_timer_hours")
        val LAST_TIMER_MINUTES = intPreferencesKey("last_timer_minutes")
        val LAST_TIMER_SECONDS = intPreferencesKey("last_timer_seconds")
    }
    // Flows to observe last used timer values
    val lastTimerHours: Flow<Int> = context.dataStore.data.map { it[Keys.LAST_TIMER_HOURS] ?: 0 }
    val lastTimerMinutes: Flow<Int> = context.dataStore.data.map { it[Keys.LAST_TIMER_MINUTES] ?: 5 }
    val lastTimerSeconds: Flow<Int> = context.dataStore.data.map { it[Keys.LAST_TIMER_SECONDS] ?: 0 }

    // Save last used timer values
    suspend fun setLastTimerValues(hours: Int, minutes: Int, seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_TIMER_HOURS] = hours
            prefs[Keys.LAST_TIMER_MINUTES] = minutes
            prefs[Keys.LAST_TIMER_SECONDS] = seconds
        }
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            ringtoneUri          = prefs[Keys.RINGTONE_URI] ?: "",
            vibrationEnabled     = prefs[Keys.VIBRATION_ENABLED] ?: true,
            gradualVolumeEnabled = prefs[Keys.GRADUAL_VOLUME] ?: false,
            autoStopMinutes      = prefs[Keys.AUTO_STOP_MINUTES] ?: 10,
            adjustStepSeconds    = prefs[Keys.ADJUST_STEP_SECONDS] ?: 30,
            fcmEnabled           = prefs[Keys.FCM_ENABLED] ?: false,
            intentEnabled        = prefs[Keys.INTENT_ENABLED] ?: false,
            sharedSecret         = prefs[Keys.SHARED_SECRET] ?: "",
            signatureEnabled     = prefs[Keys.SIGNATURE_ENABLED] ?: false,
            replayWindowMinutes  = prefs[Keys.REPLAY_WINDOW_MINUTES] ?: 5,
            linkButtonText       = prefs[Keys.LINK_BUTTON_TEXT] ?: "Open link",
            replaceLocalhostInLinks = prefs[Keys.REPLACE_LOCALHOST] ?: false,
            localhostReplacement = prefs[Keys.LOCALHOST_REPLACEMENT] ?: ""
        )
    }

    suspend fun update(block: suspend (AppSettings) -> AppSettings) {
        context.dataStore.updateData { prefs ->
            val current = AppSettings(
                ringtoneUri          = prefs[Keys.RINGTONE_URI] ?: "",
                vibrationEnabled     = prefs[Keys.VIBRATION_ENABLED] ?: true,
                gradualVolumeEnabled = prefs[Keys.GRADUAL_VOLUME] ?: false,
                autoStopMinutes      = prefs[Keys.AUTO_STOP_MINUTES] ?: 10,
                adjustStepSeconds    = prefs[Keys.ADJUST_STEP_SECONDS] ?: 30,
                fcmEnabled           = prefs[Keys.FCM_ENABLED] ?: false,
                intentEnabled        = prefs[Keys.INTENT_ENABLED] ?: false,
                sharedSecret         = prefs[Keys.SHARED_SECRET] ?: "",
                signatureEnabled     = prefs[Keys.SIGNATURE_ENABLED] ?: false,
                replayWindowMinutes  = prefs[Keys.REPLAY_WINDOW_MINUTES] ?: 5,
                linkButtonText       = prefs[Keys.LINK_BUTTON_TEXT] ?: "Open link",
                replaceLocalhostInLinks = prefs[Keys.REPLACE_LOCALHOST] ?: false,
                localhostReplacement = prefs[Keys.LOCALHOST_REPLACEMENT] ?: ""
            )
            val updated = block(current)
            prefs.toMutablePreferences().apply {
                this[Keys.RINGTONE_URI]          = updated.ringtoneUri
                this[Keys.VIBRATION_ENABLED]     = updated.vibrationEnabled
                this[Keys.GRADUAL_VOLUME]        = updated.gradualVolumeEnabled
                this[Keys.AUTO_STOP_MINUTES]     = updated.autoStopMinutes
                this[Keys.ADJUST_STEP_SECONDS]   = updated.adjustStepSeconds
                this[Keys.FCM_ENABLED]           = updated.fcmEnabled
                this[Keys.INTENT_ENABLED]        = updated.intentEnabled
                this[Keys.SHARED_SECRET]         = updated.sharedSecret
                this[Keys.SIGNATURE_ENABLED]     = updated.signatureEnabled
                this[Keys.REPLAY_WINDOW_MINUTES] = updated.replayWindowMinutes
                this[Keys.LINK_BUTTON_TEXT]      = updated.linkButtonText
                this[Keys.REPLACE_LOCALHOST]     = updated.replaceLocalhostInLinks
                this[Keys.LOCALHOST_REPLACEMENT] = updated.localhostReplacement
            }
        }
    }
}

