package com.example

import android.app.Application
import com.example.core.notifications.TransferForegroundService
import com.example.di.AirLinkContainer

class AirLinkApplication : Application() {
    lateinit var container: AirLinkContainer
        private set

    override fun onCreate() {
        super.onCreate()
        TransferForegroundService.ensureChannels(this)
        container = AirLinkContainer(this)
        container.connectionManager.initialize()
    }
}
