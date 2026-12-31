package com.centum.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.centum.app.core.AppPrefs
import com.centum.app.core.MonthClock
import com.centum.app.data.Repo
import com.centum.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CentumApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        AppPrefs.init(this)
        if (AppPrefs.installMonth == 0) AppPrefs.installMonth = com.centum.app.core.TimeX.monthKey(System.currentTimeMillis())
        AppPrefs.lastRunAt = System.currentTimeMillis()
        Repo.init(this)
        createChannel()
        MonthClock.tick()
        appScope.launch { runCatching { WidgetUpdater.updateNow(this@CentumApp) } }
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "限额提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "花到 80% 和 90% 时提醒"
                enableVibration(true)
            },
        )
    }

    companion object {
        const val CH_ALERT = "limit_alert"
        lateinit var instance: CentumApp
            private set
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
