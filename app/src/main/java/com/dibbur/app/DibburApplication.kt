package com.dibbur.app

import android.app.Application
import com.dibbur.app.asr.AudioCapture
import com.dibbur.app.asr.ModelManager
import com.dibbur.app.asr.ParakeetEngine
import com.dibbur.app.data.DibburDatabase
import com.dibbur.app.data.SettingsStore
import com.dibbur.app.update.AppUpdater

class DibburApplication : Application() {
    lateinit var database: DibburDatabase
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var modelManager: ModelManager
        private set
    lateinit var parakeetEngine: ParakeetEngine
        private set
    lateinit var audioCapture: AudioCapture
        private set
    lateinit var appUpdater: AppUpdater
        private set

    override fun onCreate() {
        super.onCreate()
        database = DibburDatabase.getInstance(this)
        settingsStore = SettingsStore(this)
        modelManager = ModelManager(this).apply {
            refreshStatus()
        }
        parakeetEngine = ParakeetEngine(modelManager)
        audioCapture = AudioCapture()
        appUpdater = AppUpdater(this)
    }
}
