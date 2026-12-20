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
        repository = PlannerRepository(db.plannerDao(), prefs, notificationScheduler)
    }
}
