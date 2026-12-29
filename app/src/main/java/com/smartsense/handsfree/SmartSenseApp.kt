package com.smartsense.handsfree

import android.app.Application
import com.smartsense.handsfree.data.SettingsRepository
import com.smartsense.handsfree.engine.ControlOrchestrator

class SmartSenseApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var orchestrator: ControlOrchestrator
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settingsRepository = SettingsRepository(this)
        orchestrator = ControlOrchestrator(this, settingsRepository)
    }

    companion object {
        lateinit var instance: SmartSenseApp
            private set
    }
}
