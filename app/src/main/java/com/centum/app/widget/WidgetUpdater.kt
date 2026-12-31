package com.centum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.centum.app.CentumApp
import com.centum.app.MainActivity
import com.centum.app.R
import com.centum.app.core.Money
import com.centum.app.data.Repo
import kotlinx.coroutines.launch

object WidgetUpdater {
    fun update(context: Context) {
        val app = context.applicationContext
        CentumApp.appScope.launch { runCatching { updateNow(app) } }
    }

    suspend fun updateNow(app: Context) {
        val s = Repo.guardNow()
        val pct = if (s.limitFen > 0) ((s.spentFen.toLong() * 1000L) / s.limitFen).toInt().coerceIn(0, 1000) else 0
        val rv = RemoteViews(app.packageName, R.layout.widget_centum)
        rv.setTextViewText(R.id.w_left, "本月还剩")
        rv.setTextViewText(R.id.w_amount, "¥" + Money.yuan(s.leftFen))
        rv.setTextViewText(R.id.w_sub, "已花 ${Money.yuan(s.spentFen)} 限额 ${Money.yuan(s.limitFen)}")
        rv.setProgressBar(R.id.w_bar, 1000, pct, false)
        val pi = PendingIntent.getActivity(
            app, 0,
            Intent(app, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        rv.setOnClickPendingIntent(R.id.w_root, pi)
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, CentumWidgetProvider::class.java))
        if (ids != null && ids.isNotEmpty()) mgr.updateAppWidget(ids, rv)
    }
}
