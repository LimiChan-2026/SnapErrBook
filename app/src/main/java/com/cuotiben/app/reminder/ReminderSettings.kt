package com.cuotiben.app.reminder

import android.content.Context

class ReminderSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    companion object {
        private const val PREFS = "cuotiben_settings"
        private const val KEY_ENABLED = "reminder_enabled"
    }
}
