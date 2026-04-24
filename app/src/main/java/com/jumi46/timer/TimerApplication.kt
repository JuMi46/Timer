package com.jumi46.timer

import android.app.Application
import com.jumi46.timer.notification.NotificationChannels

class TimerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
    }
}

