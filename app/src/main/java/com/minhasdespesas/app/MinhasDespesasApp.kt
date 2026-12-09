package com.minhasdespesas.app

import android.app.Application
import com.minhasdespesas.app.di.AppContainer
import com.minhasdespesas.app.worker.DueReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MinhasDespesasApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        CoroutineScope(Dispatchers.IO).launch {
            if (container.settingsDataStore.remindersEnabled.first()) {
                DueReminderWorker.schedule(this@MinhasDespesasApp)
            }
        }
    }
}
