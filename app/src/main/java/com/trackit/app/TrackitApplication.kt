package com.trackit.app

import android.app.Application
import com.trackit.app.core.notifications.ReminderScheduler
import com.trackit.app.core.notifications.TrackitNotificationChannels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TrackitApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TrackitNotificationChannels.create(this)
        ReminderScheduler.schedule(this)
    }
}
