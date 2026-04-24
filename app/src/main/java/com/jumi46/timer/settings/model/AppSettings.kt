package com.jumi46.timer.settings.model

data class AppSettings(
    val ringtoneUri: String = "",           // empty = default alarm ringtone
    val vibrationEnabled: Boolean = true,
    val gradualVolumeEnabled: Boolean = false,
    val autoStopMinutes: Int = 10,
    val adjustStepSeconds: Int = 30,
    val fcmEnabled: Boolean = true,
    val intentEnabled: Boolean = true,
    val sharedSecret: String = "",
    val signatureEnabled: Boolean = false,  // off by default for first-run setup
    val replayWindowMinutes: Int = 5,
    val linkButtonText: String = "Open link",   // default value for Link button text
    val replaceLocalhostInLinks: Boolean = false,
    val localhostReplacement: String = ""
)

