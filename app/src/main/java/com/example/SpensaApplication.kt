package com.example

import android.app.Application
import com.example.data.PortalRepository
import com.example.data.UserPreferencesRepository
import com.example.data.local.AppDatabase

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val portalRepository: PortalRepository by lazy { PortalRepository(database.portalDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }
}

class SpensaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
