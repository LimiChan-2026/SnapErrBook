package com.cuotiben.app

import android.app.Application
import com.cuotiben.app.reminder.ReminderScheduler

class CuotiBenApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (container.reminderSettings.enabled) {
            ReminderScheduler.schedule(this)
        }
    }
}
