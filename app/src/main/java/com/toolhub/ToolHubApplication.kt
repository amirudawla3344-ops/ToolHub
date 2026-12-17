package com.toolhub

import android.app.Application
import com.toolhub.bot.AutoFixBot
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ToolHubApplication : Application() {

    @Inject
    lateinit var autoFixBot: AutoFixBot

    override fun onCreate() {
        super.onCreate()
        autoFixBot.start()
    }
}