package com.yolomedia

import android.app.Application
import com.yolomedia.data.preferences.AppPreferences
import com.yolomedia.ui.theme.ThemeManager

class YoloMediaApp : Application() {

    lateinit var prefs: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        INSTANCE = this
        prefs = AppPreferences(this)
        ThemeManager.apply(prefs.themeMode)
    }

    companion object {
        @Volatile
        private lateinit var INSTANCE: YoloMediaApp

        fun get(): YoloMediaApp = INSTANCE
    }
}
