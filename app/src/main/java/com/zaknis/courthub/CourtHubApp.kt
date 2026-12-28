package com.zaknis.courthub

import android.app.Application
import com.zaknis.courthub.di.AppContainer
import kotlinx.coroutines.launch

class CourtHubApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.systemNotifier.buatChannel()
        container.appScope.launch { container.notificationWork.pantauSesi() }
    }
}
