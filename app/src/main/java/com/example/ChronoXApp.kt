package com.example

import android.app.Application
import android.content.Context
import com.example.alarm.AlarmScheduler
import com.example.alarm.NotificationChannels
import com.example.data.local.AlarmRepository
import com.example.data.local.ChronoXDatabase
import com.example.data.local.WorldClockRepository
import com.example.data.preferences.SettingsRepository

class AppContainer(context: Context) {
    private val database = ChronoXDatabase.getInstance(context)
    private val dao = database.chronoXDao()

    val alarmRepository = AlarmRepository(dao)
    val worldClockRepository = WorldClockRepository(dao)
    val settingsRepository = SettingsRepository(context)
    val alarmScheduler = AlarmScheduler(context, alarmRepository, settingsRepository)
}

class ChronoXApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        container = AppContainer(this)
    }
}
