package com.creatordesk.app

import android.app.Application
import android.content.Context
import com.creatordesk.app.data.AppDatabase
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.SettingsStore

class CreatorDeskApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Simple manual dependency container. Everything lives on the device. */
class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)
    val repository = CreatorRepository(database)
    val settings = SettingsStore(context)
}
