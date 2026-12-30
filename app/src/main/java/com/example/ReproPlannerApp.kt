package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.PlannerRepository
import com.example.data.PreferencesStore
import com.example.notifications.NotificationHelper
import com.example.notifications.NotificationScheduler

class ReproPlannerApp : Application() {
    lateinit var notificationScheduler: NotificationScheduler
        private set

    lateinit var repository: PlannerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        notificationScheduler = NotificationScheduler(this)
        repository = PlannerRepository(this, db.plannerDao(), prefs, notificationScheduler)
        val cached = com.example.ui.theme.SplashThemeCache.readSettings(this)
        com.example.ui.theme.AppIconManager.applyNightMode(this, cached.isDarkMode)
        com.example.audio.SoundEffects.isMuted = cached.soundMuted
        com.example.audio.SoundEffects.activePack = cached.soundPack
        com.example.audio.SoundEffects.mutedEffects = cached.mutedEffectsSet
        com.example.audio.SoundEffects.effectPacks = cached.effectPacksMap
        com.example.audio.SoundEffects.init(this, cached.soundPack)
    }
}
