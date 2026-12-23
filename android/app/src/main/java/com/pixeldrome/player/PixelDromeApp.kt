package com.pixeldrome.player

import android.app.Application
import android.content.Context
import com.pixeldrome.player.data.SettingsRepository

/** Tiny hand-rolled DI container. */
class AppContainer(context: Context) {
    val settingsRepository: SettingsRepository = SettingsRepository(context)
}

class PixelDromeApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
