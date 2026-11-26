package com.zmod.ad5x.control

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

/** Home-screen widget showing the last known print state. Updated from MainViewModel polling. */
class StatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, baseViews(context)) }
    }

    companion object {
        fun baseViews(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_layout)

        fun update(context: Context, status: String, file: String, progress: Int, temps: String) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, StatusWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { id ->
                val views = baseViews(context)
                views.setTextViewText(R.id.widget_status, "AD5X · $status")
                views.setTextViewText(R.id.widget_file, file.ifBlank { "—" })
                views.setTextViewText(R.id.widget_progress, "$progress%")
                views.setTextViewText(R.id.widget_temps, temps)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
