package com.cuotiben.app

import android.app.Application
import android.util.Log
import com.cuotiben.app.reminder.ReminderScheduler

class SnapErrBookApplication : Application() {

    companion object {
        private const val TAG = "SnapErrBook"
    }

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (container.reminderSettings.enabled) {
            runCatching { ReminderScheduler.schedule(this) }
                .onFailure { Log.w(TAG, "提醒调度失败，不影响启动", it) }
        }
    }
}
